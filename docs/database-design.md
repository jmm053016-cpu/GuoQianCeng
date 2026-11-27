# 蛋糕预订点单小程序数据库设计

> 文档版本：V1.0  
> 文档状态：数据库基线草案  
> 数据库：MySQL 8+  
> 更新时间：2026-11-23

## 1. 设计原则

1. 核心业务表使用 `snake_case` 命名，主键使用 `BIGINT`，业务编号使用独立字符串。
2. 金额使用 `DECIMAL(10,2)`，时间统一保存为数据库时间并由应用层按门店时区展示。
3. 商品、分类和选项使用状态控制或逻辑删除，历史订单依赖快照。
4. 顾客、后台员工和支付回调使用独立身份边界。
5. 订单、支付、退款、预约占位和操作日志独立建表，保证可追溯。
6. 表结构通过 Flyway 或 Liquibase 迁移脚本维护，禁止手工修改未知环境。

## 2. 数据域关系

```mermaid
erDiagram
    shop ||--o{ category : contains
    category ||--o{ cake_product : groups
    cake_product ||--o{ cake_sku : sells
    cake_product ||--o{ option_group : configures
    option_group ||--o{ option_item : has
    sys_user ||--o{ user_address : owns
    sys_user ||--o{ cart : owns
    cart ||--o{ cart_item : contains
    sys_user ||--o{ cake_order : places
    cake_order ||--o{ order_item : contains
    cake_order ||--o{ order_status_log : records
    cake_order ||--o{ payment_record : pays
    cake_order ||--o| fulfillment_info : fulfills
    reservation_slot ||--o{ reservation_hold : reserves
    cake_order ||--o| reservation_hold : occupies
    sys_user ||--o{ custom_request : submits
    custom_request ||--o{ custom_attachment : includes
```

## 3. 通用字段和约定

业务表默认包含以下字段，纯关联表可按实际需要简化。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | `BIGINT UNSIGNED` | 主键 |
| `created_at` | `DATETIME(3)` | 创建时间 |
| `updated_at` | `DATETIME(3)` | 最后更新时间 |
| `deleted` | `TINYINT` | 逻辑删除标记，默认 0 |
| `version` | `INT` | 乐观锁版本，涉及并发更新的表使用 |

状态字段使用字符串枚举，应用层统一维护合法值。所有唯一索引应考虑逻辑删除条件，推荐使用业务状态和独立业务编号避免历史数据冲突。

## 4. 账号、门店和权限

### 4.1 `sys_user` 顾客账号

| 字段 | 类型 | 约束/说明 |
| --- | --- | --- |
| `id` | `BIGINT` | PK |
| `openid` | `VARCHAR(64)` | UNIQUE，微信用户标识 |
| `unionid` | `VARCHAR(64)` | 可空，按微信配置使用 |
| `nickname` | `VARCHAR(64)` | 昵称 |
| `avatar_url` | `VARCHAR(512)` | 头像地址 |
| `phone` | `VARCHAR(32)` | 可空，授权后保存 |
| `status` | `VARCHAR(20)` | `ACTIVE`、`DISABLED` |
| `last_login_at` | `DATETIME(3)` | 最近登录时间 |

索引 `uk_sys_user_openid`、`idx_sys_user_phone`。

### 4.2 `admin_user` 后台员工

| 字段 | 类型 | 约束/说明 |
| --- | --- | --- |
| `id` | `BIGINT` | PK |
| `username` | `VARCHAR(64)` | UNIQUE |
| `password_hash` | `VARCHAR(255)` | 只保存哈希 |
| `display_name` | `VARCHAR(64)` | 展示名称 |
| `phone` | `VARCHAR(32)` | 可空 |
| `status` | `VARCHAR(20)` | `ACTIVE`、`DISABLED` |
| `last_login_at` | `DATETIME(3)` | 最近登录时间 |

### 4.3 `admin_role`、`admin_user_role`

`admin_role` 保存角色编码、名称和状态。`admin_user_role` 保存员工与角色关联，唯一键为 `admin_user_id + role_id`。MVP 角色建议 `OWNER`、`MANAGER`、`STAFF`、`PRODUCTION`。

### 4.4 `shop` 门店

| 字段 | 类型 | 约束/说明 |
| --- | --- | --- |
| `id` | `BIGINT` | PK |
| `name` | `VARCHAR(128)` | 门店名称 |
| `logo_url` | `VARCHAR(512)` | Logo |
| `phone` | `VARCHAR(32)` | 联系电话 |
| `address` | `VARCHAR(255)` | 门店地址 |
| `latitude` / `longitude` | `DECIMAL(10,7)` | 可空，地图导航 |
| `business_hours_json` | `JSON` | 每周营业时间 |
| `announcement` | `TEXT` | 首页公告 |
| `service_qr_url` | `VARCHAR(512)` | 客服二维码 |
| `pickup_enabled` | `TINYINT` | 是否支持自提 |
| `delivery_enabled` | `TINYINT` | 是否支持配送 |
| `delivery_rule_json` | `JSON` | 配送区域、费用和时效配置 |
| `status` | `VARCHAR(20)` | `OPEN`、`CLOSED` |

## 5. 商品和规格

### 5.1 `category`

字段包括 `id`、`shop_id`、`name`、`sort_no`、`status`、通用字段。唯一键为 `shop_id + name`，查询索引为 `shop_id + status + sort_no`。

### 5.2 `cake_product`

| 字段 | 类型 | 约束/说明 |
| --- | --- | --- |
| `id` | `BIGINT` | PK |
| `shop_id` | `BIGINT` | FK 逻辑关联门店 |
| `category_id` | `BIGINT` | 所属分类 |
| `name` | `VARCHAR(128)` | 商品名称 |
| `subtitle` | `VARCHAR(255)` | 简短卖点 |
| `description` | `TEXT` | 商品说明 |
| `cover_url` | `VARCHAR(512)` | 封面图 |
| `gallery_json` | `JSON` | 图片顺序或由资源表替代 |
| `min_prepare_minutes` | `INT` | 最少制作提前时间 |
| `status` | `VARCHAR(20)` | `DRAFT`、`ON_SALE`、`OFF_SALE` |
| `booking_status` | `VARCHAR(20)` | `AVAILABLE`、`UNAVAILABLE` |
| `sort_no` | `INT` | 展示排序 |

索引 `idx_product_shop_status`、`idx_product_category_status`。

### 5.3 `cake_sku`

| 字段 | 类型 | 约束/说明 |
| --- | --- | --- |
| `id` | `BIGINT` | PK |
| `product_id` | `BIGINT` | 所属商品 |
| `sku_code` | `VARCHAR(64)` | 门店内唯一 |
| `name` | `VARCHAR(128)` | 规格名称，如 6 英寸 |
| `size_label` | `VARCHAR(64)` | 尺寸展示 |
| `base_price` | `DECIMAL(10,2)` | 基础价格 |
| `stock_mode` | `VARCHAR(20)` | `UNLIMITED` 或 `MANUAL` |
| `stock_quantity` | `INT` | 可空，按库存模式使用 |
| `status` | `VARCHAR(20)` | `ACTIVE`、`INACTIVE` |

唯一键 `product_id + sku_code`，价格和库存变更写入操作日志。

### 5.4 `option_group`、`option_item`

`option_group` 保存商品的选项组，如口味、夹心、装饰，字段包括 `product_id`、`name`、`selection_type`、`required`、`min_select`、`max_select`、`sort_no`、`status`。`option_item` 保存组内选项、`extra_price`、`status` 和排序。选项组合由订单明细保存，前端不得提交价格作为可信字段。

### 5.5 `file_resource`

保存上传文件的 `business_type`、`business_id`、`file_key`、`url`、`mime_type`、`size_bytes`、`uploader_type`、`uploader_id`、`status`。参考图片和商品图片按业务类型控制访问权限。

## 6. 顾客、购物车和预约

### 6.1 `user_address`

字段包括 `user_id`、`receiver_name`、`receiver_phone`、`province`、`city`、`district`、`detail_address`、`longitude`、`latitude`、`is_default`、`status`。索引为 `user_id + status`。

### 6.2 `cart`、`cart_item`

`cart` 按 `user_id + shop_id` 唯一。`cart_item` 保存 `product_id`、`sku_id`、`quantity`、`selected_options_json`、`selection_hash`、`checked` 和 `status`。唯一键为 `cart_id + selection_hash`，商品价格不在购物车中作为最终事实来源。

### 6.3 `reservation_calendar`

保存门店某日期的营业和预约规则。

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `shop_id` | `BIGINT` | 门店 |
| `booking_date` | `DATE` | 预约日期 |
| `is_open` | `TINYINT` | 是否开放预约 |
| `min_advance_minutes` | `INT` | 最少提前时间 |
| `max_advance_days` | `INT` | 最远可预约天数 |
| `remark` | `VARCHAR(255)` | 特殊日期说明 |

唯一键 `shop_id + booking_date`。

### 6.4 `reservation_slot`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | `BIGINT` | PK |
| `shop_id` | `BIGINT` | 门店 |
| `booking_date` | `DATE` | 日期 |
| `start_time` / `end_time` | `TIME` | 时间段 |
| `capacity` | `INT` | 最大容量 |
| `occupied_count` | `INT` | 已占用数量 |
| `status` | `VARCHAR(20)` | `OPEN`、`CLOSED`、`FULL` |
| `version` | `INT` | 并发控制 |

唯一键 `shop_id + booking_date + start_time + end_time`，更新时使用 `occupied_count < capacity` 条件。

### 6.5 `reservation_hold`

保存订单对档期的占用，字段包括 `slot_id`、`order_id`、`hold_type`、`quantity`、`status`、`expires_at`、`released_at`。唯一键 `order_id + slot_id`，用于支付超时和取消时幂等释放。

## 7. 订单、履约和支付

### 7.1 `cake_order`

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `id` | `BIGINT` | PK |
| `order_no` | `VARCHAR(32)` | UNIQUE，业务订单号 |
| `user_id` | `BIGINT` | 顾客 |
| `shop_id` | `BIGINT` | 门店 |
| `fulfillment_type` | `VARCHAR(20)` | `PICKUP`、`DELIVERY` |
| `reservation_slot_id` | `BIGINT` | 预约档期 |
| `booking_date` | `DATE` | 预约日期快照 |
| `booking_start_time` / `booking_end_time` | `TIME` | 预约时间快照 |
| `items_amount` | `DECIMAL(10,2)` | 商品金额 |
| `delivery_fee` | `DECIMAL(10,2)` | 配送费 |
| `discount_amount` | `DECIMAL(10,2)` | 优惠金额，MVP 默认为 0 |
| `payable_amount` | `DECIMAL(10,2)` | 应付金额 |
| `paid_amount` | `DECIMAL(10,2)` | 已支付金额 |
| `payment_status` | `VARCHAR(20)` | `UNPAID`、`PAID`、`REFUNDING`、`REFUNDED` |
| `order_status` | `VARCHAR(24)` | 需求基准中的订单状态 |
| `contact_name` / `contact_phone` | `VARCHAR(64)` / `VARCHAR(32)` | 联系人快照 |
| `greeting_text` | `VARCHAR(255)` | 蛋糕文字 |
| `card_text` | `TEXT` | 贺卡内容 |
| `production_note` | `TEXT` | 制作备注 |
| `cancel_reason` | `VARCHAR(255)` | 取消原因 |
| `source` | `VARCHAR(20)` | `MINI_PROGRAM`、`ADMIN` |
| `expired_at` | `DATETIME(3)` | 待支付超时时间 |

索引 `uk_cake_order_no`、`idx_order_user_status`、`idx_order_shop_date_status`。

### 7.2 `order_item`

保存 `order_id`、`product_id`、`sku_id`、`product_name_snapshot`、`cover_url_snapshot`、`sku_name_snapshot`、`options_snapshot_json`、`unit_price`、`quantity`、`line_amount`。商品和 SKU 删除、改名或改价不能影响这些字段。

### 7.3 `order_status_log`

保存 `order_id`、`from_status`、`to_status`、`operator_type`、`operator_id`、`reason`、`created_at`。订单详情按创建时间升序展示时间线。

### 7.4 `fulfillment_info`

保存 `order_id`、`fulfillment_type`、自提 `pickup_code`、`verified_at`、配送 `receiver_name`、`receiver_phone`、`province`、`city`、`district`、`detail_address`、`delivery_remark`、`delivery_status`。配送地址以订单创建时快照为准，用户后续修改地址不影响历史订单。

### 7.5 `payment_record`

保存 `order_id`、`payment_no`、`provider`、`provider_transaction_no`、`amount`、`status`、`prepay_payload_json`、`notify_payload_digest`、`paid_at`。唯一键为 `payment_no`，支付回调以支付单号、订单号和金额共同校验。

### 7.6 `refund_record`

保存 `order_id`、`refund_no`、`provider_refund_no`、`refund_amount`、`reason`、`status`、`requested_by`、`completed_at`。唯一键为 `refund_no`，退款回调可重复执行。

## 8. 定制、日志和幂等

### 8.1 `custom_request`

字段包括 `request_no`、`user_id`、`shop_id`、`theme`、`size_preference`、`flavor_preference`、`budget_min`、`budget_max`、`expected_date`、`message_text`、`contact_name`、`contact_phone`、`status`、`admin_note`、`converted_order_id`。状态建议为 `PENDING_CONTACT`、`COMMUNICATING`、`QUOTED`、`CONFIRMED`、`REJECTED`、`CONVERTED`。

### 8.2 `custom_attachment`

保存 `custom_request_id`、`file_resource_id`、`sort_no`。访问权限跟随定制需求的顾客和后台角色。

### 8.3 `operation_log`

保存 `operator_type`、`operator_id`、`module`、`action`、`business_type`、`business_id`、`request_id`、`detail_json`、`created_at`。密码、令牌和支付密钥不得进入 `detail_json`。

### 8.4 `idempotency_record`

保存 `idempotency_key`、`scene`、`request_hash`、`business_no`、`response_json`、`status`、`expires_at`。唯一键为 `scene + idempotency_key`，用于创建订单、支付回调、取消和退款等场景。

## 9. 状态和枚举

状态值由 Java 枚举和数据库约束共同维护。接口层返回稳定编码和中文展示文案，前端不得自行推断非法状态流转。

| 对象 | 关键状态 |
| --- | --- |
| 商品 | `DRAFT`、`ON_SALE`、`OFF_SALE` |
| SKU/选项 | `ACTIVE`、`INACTIVE` |
| 预约档期 | `OPEN`、`CLOSED`、`FULL` |
| 订单 | `PENDING_PAYMENT`、`PAID`、`ACCEPTED`、`PREPARING`、`READY`、`DELIVERING`、`COMPLETED`、`CANCELLED`、`EXPIRED`、`REFUNDING`、`REFUNDED` |
| 支付 | `UNPAID`、`PAID`、`REFUNDING`、`REFUNDED`、`FAILED` |
| 配送 | `PENDING`、`DELIVERING`、`DELIVERED`、`CANCELLED` |

## 10. 事务和索引要求

### 10.1 创建订单事务

1. 校验用户、门店、商品、SKU、选项和履约信息。
2. 读取当前价格并计算金额。
3. 条件更新档期占用量。
4. 写入订单、明细、履约信息、预约占用和状态日志。
5. 任一步骤失败则整体回滚。

### 10.2 支付回调事务

1. 验证签名、商户、订单号和金额。
2. 检查幂等记录和支付记录。
3. 更新支付状态和订单状态。
4. 写入状态日志并提交事务。

### 10.3 索引原则

- 订单查询以 `shop_id`、`user_id`、`order_status`、`created_at` 和 `booking_date` 组合索引为主。
- 档期必须有门店、日期和时间段唯一索引。
- 商品列表必须覆盖门店、分类、状态和排序字段。
- 任何新增索引先评估写入成本和历史数据规模。

## 11. 数据安全和保留

- 手机号、地址和参考图片按业务需要访问，后台接口执行角色校验。
- 日志和测试数据脱敏，开发环境使用虚拟用户和模拟支付。
- 订单和支付记录按财务及门店要求保留，删除顾客资料时保留必要的交易审计字段。
- 生产数据迁移前完成备份、校验和回滚预案，禁止直接执行破坏性 SQL。
