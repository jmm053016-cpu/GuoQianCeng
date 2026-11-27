# 蛋糕预订点单小程序

当前阶段已完成工程骨架和数据库迁移设计，业务模块尚未实现。

## 目录

- `backend` Spring Boot 统一后端
- `frontend/admin-console` Vue 3 商家管理后台
- `frontend/mini-program` 微信原生小程序
- `docs/mini-program-api-contract.md` 小程序接口契约和适配说明
- `deploy` 本地 MySQL 和 Redis 开发环境
- `docs` 需求、架构、数据库、接口和执行文档

## 本地基础设施

```powershell
docker compose -f deploy/docker-compose.yml up -d
```

启动后端。

```powershell
cd backend
mvn spring-boot:run
```

Flyway 会在后端启动时按版本执行 `backend/src/main/resources/db/migration` 下的迁移脚本。

开发环境密码只用于本地示例，真实环境必须通过环境变量或受控密钥管理提供。


