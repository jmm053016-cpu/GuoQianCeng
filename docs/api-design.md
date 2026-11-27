# 蛋糕预订点单小程序接口设计

> 文档版本：V1.0  
> 文档状态：接口基线草案  
> 协议：HTTPS + JSON  
> 接口前缀：`/api/mini/v1`、`/api/admin/v1`  
> 更新时间：2026-11-23

## 1. 通用约定

### 1.1 请求和响应

请求使用 `Content-Type: application/json`。成功响应使用统一结构。

```json
{
  "success": true,
  "code": "OK",
  "message": "操作成功",
  "data": {},
  "requestId": "req_20261123_xxx"
}
```

失败响应保留 `requestId`，便于客服和后台根据订单号、请求 ID 排查。

```json
{
  "success": false,
  "code": "RESERVATION_FULL",
  "message": "所选时间段已满，请重新选择",
  "data": null,
  "requestId": "req_20261123_xxx"
}
```

### 1.2 分页

列表接口使用 `page`、`pageSize`、`sort` 查询参数，响应格式如下。

```json
{
  "items": [],
  "page": 1,
  "pageSize": 20,
  "total": 0
}
```

### 1.3 认证

- 小程序登录后使用 `Authorization: Bearer <mini-token>`。
- 管理后台使用 `Authorization: Bearer <admin-token>`。
- 支付回调不使用用户令牌，使用微信签名和商户配置验证。
- 顾客接口默认只返回当前用户有权访问的数据。

### 1.4 幂等和版本

创建订单、支付回调、取消订单和退款请求必须携带 `Idempotency-Key`。后台状态更新可携带 `If-Match` 或业务版本号，服务端检测并发修改。

## 2. 错误码

| HTTP | 错误码 | 含义 |
| --- | --- | --- |
| 400 | `INVALID_PARAMETER` | 参数格式或取值错误 |
| 401 | `UNAUTHORIZED` | 未登录或令牌失效 |
| 403 | `FORBIDDEN` | 无权限访问 |
| 404 | `RESOURCE_NOT_FOUND` | 资源不存在或不可见 |
| 409 | `STATE_CONFLICT` | 状态不允许当前操作 |
| 409 | `RESERVATION_FULL` | 档期已满 |
| 409 | `PRICE_CHANGED` | 价格或商品状态发生变化 |
| 409 | `IDEMPOTENCY_REPLAY` | 返回已处理的幂等结果 |
| 422 | `BUSINESS_RULE_VIOLATION` | 违反业务规则 |
| 429 | `TOO_MANY_REQUESTS` | 请求频率过高 |
| 500 | `INTERNAL_ERROR` | 服务端异常 |
| 502 | `EXTERNAL_SERVICE_ERROR` | 外部服务异常 |

## 3. 小程序接口

### 3.1 登录和店铺

| 方法 | 路径 | 登录 | 说明 |
| --- | --- | --- | --- |
| `POST` | `/auth/wechat-login` | 否 | 使用微信 `code` 换取小程序会话 |
| `GET` | `/auth/me` | 是 | 获取当前顾客资料 |
| `GET` | `/shop/info` | 否 | 获取店铺名称、营业状态、公告、地址、电话和配送配置 |
| `GET` | `/shop/service` | 否 | 获取客服二维码和联系电话 |

`POST /auth/wechat-login` 请求示例。

```json
{ "code": "wx_login_code", "privacyAgreed": true }
```

### 3.2 商品目录

| 方法 | 路径 | 登录 | 说明 |
| --- | --- | --- | --- |
| `GET` | `/categories` | 否 | 获取启用分类 |
| `GET` | `/products` | 否 | 分页查询商品，支持 `categoryId`、`keyword`、`sort` |
| `GET` | `/products/{productId}` | 否 | 获取商品详情、SKU 和选项组 |
| `GET` | `/products/{productId}/availability` | 否 | 查询商品可售和可预约状态 |

商品详情返回的价格是展示值，结算时由服务端重新读取。选项结构示例。

```json
{
  "id": 101,
  "name": "芒果奶油蛋糕",
  "coverUrl": "https://example.com/cake.jpg",
  "skus": [
    { "id": 1001, "name": "6英寸", "basePrice": 198.00 }
  ],
  "optionGroups": [
    {
      "id": 11,
      "name": "夹心",
      "required": true,
      "selectionType": "SINGLE",
      "items": [
        { "id": 111, "name": "芒果", "extraPrice": 0.00 }
      ]
    }
  ]
}
```

### 3.3 购物车

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `GET` | `/cart` | 获取当前用户购物车 |
| `POST` | `/cart/items` | 添加商品、SKU、选项和数量 |
| `PUT` | `/cart/items/{itemId}` | 修改数量或勾选状态 |
| `DELETE` | `/cart/items/{itemId}` | 删除购物车项 |
| `DELETE` | `/cart/items` | 批量删除已选项 |

添加购物车请求示例。

```json
{
  "productId": 101,
  "skuId": 1001,
  "optionItemIds": [111],
  "quantity": 1
}
```

### 3.4 地址

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `GET` | `/addresses` | 获取当前用户地址 |
| `POST` | `/addresses` | 新增地址 |
| `PUT` | `/addresses/{addressId}` | 修改地址 |
| `DELETE` | `/addresses/{addressId}` | 删除地址 |
| `POST` | `/addresses/{addressId}/default` | 设置默认地址 |

### 3.5 预约档期

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `GET` | `/reservation/slots` | 查询日期范围内可用档期 |
| `GET` | `/reservation/slots/{slotId}` | 查询指定档期的最新状态 |

查询参数包括 `startDate`、`endDate`、`fulfillmentType`。返回每个时间段的 `capacity`、`remaining`、`status`、`unavailableReason`。剩余量只是展示值，创建订单时仍需后端再次校验。

### 3.6 订单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `POST` | `/orders/preview` | 预览价格、档期和校验结果，不创建订单 |
| `POST` | `/orders` | 创建待支付订单 |
| `GET` | `/orders` | 查询本人订单，支持状态筛选和分页 |
| `GET` | `/orders/{orderId}` | 查询订单详情和状态时间线 |
| `POST` | `/orders/{orderId}/cancel` | 按规则取消订单 |
| `POST` | `/orders/{orderId}/confirm-completed` | 顾客确认完成，适用于配送订单 |
| `GET` | `/orders/{orderId}/pickup-code` | 获取本人订单的取货码展示信息 |

创建订单请求示例。

```json
{
  "items": [
    {
      "productId": 101,
      "skuId": 1001,
      "optionItemIds": [111],
      "quantity": 1
    }
  ],
  "fulfillmentType": "PICKUP",
  "reservationSlotId": 9001,
  "contact": {
    "name": "张三",
    "phone": "13800000000"
  },
  "addressId": null,
  "greetingText": "生日快乐",
  "cardText": "愿你每天开心",
  "productionNote": "请在盒内附送蜡烛"
}
```

服务端返回 `orderNo`、`orderStatus`、`paymentStatus`、金额明细、预约信息和 `paymentRequired`。前端传入的金额、商品名称和状态字段会被忽略或拒绝。

### 3.7 支付和退款

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `POST` | `/orders/{orderId}/payment/prepay` | 创建模拟或微信预支付参数 |
| `GET` | `/orders/{orderId}/payment` | 查询支付状态 |
| `POST` | `/orders/{orderId}/refunds` | 按规则提交退款申请 |
| `GET` | `/orders/{orderId}/refunds` | 查询退款记录 |
| `POST` | `/payment/wechat/notify` | 微信支付回调，免用户登录 |
| `POST` | `/payment/mock/confirm` | 开发环境模拟支付确认 |

模拟支付接口只能在非生产环境启用。微信回调必须验证签名、订单号、商户号和金额，并通过支付记录和幂等键防止重复推进订单。

### 3.8 定制需求和文件

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `POST` | `/files/presign` | 获取受控上传参数或本地上传票据 |
| `POST` | `/custom-requests` | 提交定制需求和附件 |
| `GET` | `/custom-requests` | 查询本人定制需求 |
| `GET` | `/custom-requests/{requestId}` | 查看定制处理状态 |

## 4. 管理后台接口

### 4.1 登录和基础信息

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `POST` | `/auth/login` | 后台账号登录 |
| `POST` | `/auth/refresh` | 刷新后台令牌 |
| `GET` | `/auth/me` | 当前员工和角色 |
| `GET` | `/shop` | 查询店铺配置 |
| `PUT` | `/shop` | 修改店铺配置 |
| `POST` | `/files/upload` | 后台上传商品图或客服图 |

### 4.2 商品和分类

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `GET` | `/categories` | 分类列表 |
| `POST` | `/categories` | 新增分类 |
| `PUT` | `/categories/{categoryId}` | 修改分类 |
| `POST` | `/categories/{categoryId}/status` | 启用或停用 |
| `GET` | `/products` | 商品分页和筛选 |
| `POST` | `/products` | 新增商品、SKU 和选项 |
| `GET` | `/products/{productId}` | 商品编辑详情 |
| `PUT` | `/products/{productId}` | 修改商品 |
| `POST` | `/products/{productId}/status` | 上下架或切换可预约状态 |
| `DELETE` | `/products/{productId}` | 逻辑删除 |

商品保存接口使用嵌套结构提交 SKU 和选项组，服务端校验选项组必选规则、价格和状态。

### 4.3 预约档期

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `GET` | `/reservation/calendars` | 查询营业日配置 |
| `PUT` | `/reservation/calendars/{date}` | 配置营业日和提前时间 |
| `GET` | `/reservation/slots` | 查询档期、容量和已占用量 |
| `POST` | `/reservation/slots` | 新增时间段 |
| `PUT` | `/reservation/slots/{slotId}` | 调整容量或时间 |
| `POST` | `/reservation/slots/{slotId}/close` | 关闭档期 |

已被订单引用的档期修改需校验影响范围，容量不能直接调低到已占用量以下。

### 4.4 订单和售后

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `GET` | `/orders` | 按订单号、手机号、日期、状态和履约方式筛选 |
| `GET` | `/orders/{orderId}` | 订单详情、快照和状态日志 |
| `POST` | `/orders/{orderId}/accept` | 接单 |
| `POST` | `/orders/{orderId}/reject` | 拒单并填写原因 |
| `POST` | `/orders/{orderId}/status` | 按动作更新制作或履约状态 |
| `POST` | `/orders/{orderId}/verify-pickup` | 后台核销取货码 |
| `POST` | `/orders/{orderId}/cancel` | 后台取消订单 |
| `POST` | `/orders/{orderId}/refunds` | 发起或审核退款 |
| `GET` | `/refunds` | 退款列表和处理状态 |

状态接口接收动作编码，例如 `START_PREPARING`、`MARK_READY`、`START_DELIVERY`、`COMPLETE`。服务端根据当前状态和角色判断是否允许。

### 4.5 定制和经营概览

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| `GET` | `/custom-requests` | 定制需求列表和筛选 |
| `GET` | `/custom-requests/{requestId}` | 需求详情和附件 |
| `POST` | `/custom-requests/{requestId}/status` | 更新处理状态和沟通备注 |
| `POST` | `/custom-requests/{requestId}/convert-order` | 关联或创建正式订单 |
| `GET` | `/dashboard/summary` | 订单量、销售额、待处理数和热销商品 |

## 5. 接口安全要求

- 所有接口进行身份和权限校验，不能只依赖前端隐藏按钮。
- 商品、价格、预约容量、订单状态和退款金额由服务端确认。
- 上传接口限制文件类型、大小、数量和业务归属，文件名由服务端生成。
- 日志记录请求 ID 和业务单号，不记录密码、Token、AppSecret、商户私钥和完整支付密文。
- 分页、筛选和排序字段使用白名单，避免把前端参数直接拼接为 SQL。
- 订单详情、地址、定制需求和附件按顾客或后台角色进行数据范围校验。

## 6. 状态码和前端处理

小程序遇到 `UNAUTHORIZED` 时清理本地会话并重新登录，遇到 `RESERVATION_FULL` 或 `PRICE_CHANGED` 时刷新商品和档期后让用户重新确认。后台遇到 `STATE_CONFLICT` 时刷新详情并提示当前状态，避免覆盖其他员工的操作。

## 7. 接口版本和变更

路径版本以 `/v1` 为单位。新增字段默认向后兼容，删除字段或改变状态含义需要先更新需求、数据库和任务文档，并记录变更原因、影响范围和迁移策略。
