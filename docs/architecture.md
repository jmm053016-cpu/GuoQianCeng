# 蛋糕预订点单小程序系统架构

> 文档版本：V1.0  
> 文档状态：架构基线草案  
> 适用范围：Spring Boot 后端、Vue 3 商家后台、微信原生小程序  
> 更新时间：2026-11-23

## 1. 架构目标

系统采用前后端分离和模块化单体，围绕单门店蛋糕预订建立清晰的业务边界。架构优先保证价格、预约容量、支付、订单状态和权限的一致性，保留后续接入真实支付、订阅消息、多门店和营销能力的扩展点。

## 2. 固定约束

| 层次 | 技术 | 约束 |
| --- | --- | --- |
| 顾客端 | 微信原生小程序、TypeScript/JavaScript、WXML、WXSS | 遵循微信小程序生命周期、隐私授权和网络请求规范 |
| 商家端 | Vue 3、TypeScript、Vite、Element Plus、Pinia、Vue Router | 后台接口与小程序接口分开鉴权和版本管理 |
| 后端 | Java、Spring Boot、Spring Security、MyBatis-Plus | 业务规则进入 Service 和领域模块 |
| 数据库 | MySQL 8+ | 金额使用精确小数，结构通过迁移脚本管理 |
| 缓存 | Redis | 只用于明确的缓存、幂等或短时协调场景 |
| 部署 | Docker、Nginx、HTTPS | 生产发布和真实支付需要单独授权 |
| 架构形态 | 前后端分离、模块化单体 | 第一阶段不拆分微服务 |

## 3. 系统上下文

```mermaid
flowchart LR
    C[顾客] --> MP[微信小程序]
    S[店员/店长] --> Admin[Vue 3 管理后台]
    MP -->|HTTPS JSON| API[Spring Boot API]
    Admin -->|HTTPS JSON| API
    API --> DB[(MySQL)]
    API --> Redis[(Redis)]
    API --> File[文件存储]
    API --> Wechat[微信登录/支付/订阅消息]
```

微信登录、支付、订阅消息和文件存储通过适配器或服务接口封装。开发环境可以使用模拟实现，业务模块不直接依赖供应商 SDK。

## 4. 逻辑分层

```mermaid
flowchart TB
    UI[小程序 / 管理后台] --> Controller[Controller 层]
    Controller --> App[Application Service 层]
    App --> Domain[领域模块与业务规则]
    Domain --> Repo[Mapper / Repository]
    Repo --> MySQL[(MySQL)]
    Domain --> Infra[支付、文件、通知、缓存适配器]
    Infra --> External[微信与对象存储等外部服务]
```

### 4.1 Controller 层

- 接收请求、解析身份、执行基础参数校验。
- 调用应用服务并返回统一响应结构。
- 不计算订单金额，不直接修改订单状态，不直接操作数据库事务。

### 4.2 Application Service 层

- 编排跨模块用例，如创建订单、取消订单、支付确认和更新履约状态。
- 控制事务边界和幂等入口。
- 将 DTO 转换为领域对象，并生成面向前端的 VO。

### 4.3 领域模块

- `auth` 负责微信登录、后台登录和会话。
- `user` 负责顾客信息和地址。
- `shop` 负责门店、营业规则、公告和配送配置。
- `catalog` 负责分类、商品、SKU、选项和图片。
- `cart` 负责购物车及选项组合。
- `reservation` 负责营业日、时间段、容量和占位。
- `order` 负责订单、明细、快照、状态机和取消。
- `payment` 负责模拟支付、微信预支付、回调、退款和支付状态。
- `fulfillment` 负责自提、配送和核销。
- `custom` 负责定制需求、附件和人工处理。
- `file` 负责上传、资源归属和访问控制。
- `admin` 负责后台角色、权限、操作日志和经营概览。

## 5. 代码模块建议

```text
backend/
└── src/main/java/com/example/cake/
    ├── common/          # 响应、异常、校验、分页、时钟
    ├── config/          # Spring、MyBatis、Redis、文件、环境配置
    ├── security/        # 顾客会话、后台 JWT、权限注解
    ├── auth/
    ├── user/
    ├── shop/
    ├── catalog/
    ├── cart/
    ├── reservation/
    ├── order/
    ├── payment/
    ├── fulfillment/
    ├── custom/
    ├── file/
    └── admin/
```

每个领域模块按 `controller`、`service`、`mapper`、`entity`、`dto`、`vo`、`enums` 组织。历史订单展示使用快照 VO，避免查询时重新拼装已经变化的商品资料。

## 6. 客户端架构

### 6.1 小程序

```text
frontend/mini-program/
├── pages/
│   ├── home/
│   ├── catalog/
│   ├── product-detail/
│   ├── cart/
│   ├── checkout/
│   ├── orders/
│   ├── order-detail/
│   ├── custom-request/
│   ├── addresses/
│   └── profile/
├── components/
├── services/             # API 封装、登录续期、错误处理
├── stores/               # 用户、购物车、店铺轻状态
├── styles/               # 颜色、间距、圆角、字体层级
└── utils/
```

小程序只保存展示所需的短期状态。商品价格、库存、预约容量、订单状态和权限均以服务端结果为准。模板视觉基线在 `styles` 中统一管理，保证四个主入口和弹窗、表单、空状态的一致性。

### 6.2 管理后台

管理后台使用蓝白色调作为统一视觉基线。主色、页面背景、卡片、状态标签和交互反馈通过 Element Plus 主题变量集中管理，避免页面自行定义颜色。小程序继续按照 `template_image/` 的模板风格单独维护视觉变量。

```text
frontend/admin-console/
└── src/
    ├── api/
    ├── layouts/
    ├── router/
    ├── stores/
    ├── views/
    │   ├── dashboard/
    │   ├── shop/
    │   ├── catalog/
    │   ├── reservations/
    │   ├── orders/
    │   ├── custom-requests/
    │   └── system/
    ├── components/
    └── utils/
```

后台列表和表单使用统一的分页、筛选、错误提示和权限指令。状态更新通过后端动作接口完成，页面不直接提交任意状态值。

## 7. 关键业务时序

### 7.1 创建订单

```mermaid
sequenceDiagram
    participant U as 小程序
    participant A as Order API
    participant C as Catalog
    participant R as Reservation
    participant O as MySQL
    U->>A: 提交商品、SKU、选项、档期和履约信息
    A->>C: 读取有效商品与价格
    C-->>A: 返回当前价格和可售状态
    A->>R: 校验并占用档期
    R->>O: 条件更新剩余容量
    O-->>R: 成功或容量不足
    A->>O: 写入订单、明细快照、履约信息和状态日志
    A-->>U: 返回待支付订单
```

档期占用和订单创建必须处于同一事务，或者使用可回滚的占位记录。任何一步失败都不能留下孤立占位。

### 7.2 支付确认

```mermaid
sequenceDiagram
    participant U as 小程序
    participant P as Payment API
    participant W as 微信支付或模拟支付
    participant O as MySQL
    U->>P: 请求预支付
    P->>O: 校验订单和金额
    P->>W: 创建支付单
    W-->>U: 支付交互
    W-->>P: 异步支付通知
    P->>O: 验签、金额校验、幂等更新支付和订单
    P-->>U: 查询时返回最新状态
```

支付回调不能依赖小程序前端回调。模拟支付也沿用相同的服务端确认接口，便于后续切换实现。

## 8. 一致性与并发策略

### 8.1 价格

- 订单创建只接收商品 ID、SKU ID、选项 ID 和数量。
- 服务端读取有效版本并重新计算商品金额、配送费和应付金额。
- 订单明细写入商品、SKU、选项和图片快照。
- 价格变更不修改历史订单。

### 8.2 预约容量

- `reservation_slot` 保存容量、已占用数、状态和版本号。
- 使用事务内的条件更新或行级锁保证 `occupied_count <= capacity`。
- 订单取消、支付超时和拒单按规则释放容量。
- Redis 仅在需要做幂等键、短时锁或热点读取时使用，数据库仍是最终事实来源。

### 8.3 幂等

- 创建订单、支付回调、取消订单、退款和状态更新都接受幂等键或业务唯一号。
- 重复请求返回同一业务结果，不重复创建订单、不重复占用档期、不重复退款。
- 定时任务以业务状态和版本条件执行，可安全重试。

### 8.4 订单状态机

订单状态变更只能通过领域服务的动作方法完成。动作方法校验当前状态、操作者角色、履约方式和前置条件，并写入 `order_status_log`。数据库层增加必要的唯一索引和外键逻辑校验，防止重复业务编号。

## 9. 认证与权限

| 身份 | 登录方式 | 会话建议 | 数据范围 |
| --- | --- | --- | --- |
| 顾客 | `wx.login` 换取登录态 | 服务端会话或短期 Token | 本人资料、地址、定制需求和订单 |
| 后台员工 | 用户名/密码或企业约定方式 | JWT + 刷新机制 | 按角色和门店范围授权 |
| 支付回调 | 微信签名验证 | 无用户会话 | 仅处理已验证订单 |

顾客和后台身份使用独立的用户表与权限体系。日志中不得写入 AppSecret、JWT、微信会话凭证、商户私钥或完整支付回调密文。

## 10. 外部服务适配器

```text
ExternalService
├── WechatLoginGateway
├── PaymentGateway
├── RefundGateway
├── NotificationGateway
└── ObjectStorageGateway
```

开发环境提供 `MockPaymentGateway` 和本地文件实现。生产环境替换为微信支付和受控对象存储实现，业务服务只依赖接口和统一结果对象。

## 11. 部署架构

```mermaid
flowchart LR
    Client[小程序 / 浏览器] --> Nginx[Nginx HTTPS]
    Nginx --> API[Spring Boot 容器]
    API --> MySQL[(MySQL 容器或托管实例)]
    API --> Redis[(Redis 容器或托管实例)]
    API --> Storage[对象存储或受控文件目录]
```

环境分为开发、测试和生产。每个环境使用独立数据库、密钥和外部服务配置。生产环境部署前必须完成数据库备份策略、日志保留、健康检查和回滚方案确认。

## 12. 可观测性与质量门禁

- 请求日志携带请求 ID、用户类型、接口路径和业务单号。
- 订单、支付、预约和退款记录状态变更日志。
- 对支付回调失败、预约容量不足、重复回调、文件上传失败和关键异常提供结构化日志。
- 健康检查覆盖数据库、Redis 和外部服务配置可用性。
- 交付前完成后端单元测试、接口测试、前端构建、核心流程联调和预约并发测试。

## 13. 架构决策记录

| 决策 | 结论 | 原因 |
| --- | --- | --- |
| 服务形态 | 模块化单体 | 适合单店 MVP，降低部署和联调复杂度 |
| 前端形态 | 小程序和 Vue 3 后台分离 | 满足顾客端和运营端的交互差异 |
| 价格来源 | 服务端计算 | 防止篡改，保证订单快照一致 |
| 预约事实来源 | MySQL 事务数据 | 容量必须可审计并能恢复 |
| 实时通知 | 页面查询/轮询优先 | 减少第一阶段外部依赖，后续可替换通知实现 |
| 支付 | 适配器隔离，先模拟后真实 | 开发无需真实资金操作，后续可平滑接入 |


