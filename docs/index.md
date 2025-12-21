# HoECommerce Docs Pack

## 读者导航
- Backend：先看 [architecture.md](architecture.md)（模块边界/事务幂等/状态机），再看 [data-model.md](data-model.md)（表与索引），最后看 [api.md](api.md)（契约与错误码）
- Frontend：先看 [api.md](api.md)（接口/分页/鉴权/枚举），再看 [architecture.md](architecture.md)（权限与状态流）
- Reviewer：先看 [quality-gates.md](quality-gates.md)（P0/P1 门槛与验收步骤），再用本页跑 MVP 与启动步骤

补充材料（本仓库已存在）：
- [开发工作流建议](workflow.md)
- [Prompt 工程化参考](my_docs/prompt_engineering.md)

## MVP（最小可演示闭环）
注册/登录 → 浏览/搜索商品 → 加购 → 创建订单（幂等）→ 模拟支付成功（幂等）→ 管理端发货 → 用户端订单状态/发货信息可见 → 邮件确认（MailHog 可见）→ 管理端销售统计有数据

## 运行方式（Docker 优先）
本项目目标为 Spring Boot + MySQL + Docker；建议用 Docker Compose 起基础依赖（MySQL、MailHog），后端/前端可本地或容器化运行。

### 默认端口（建议约定）
- Backend：`8080`
- MySQL：`3306`
- MailHog SMTP：`1025`
- MailHog Web UI：`8025`

### 默认账号（建议 dev 环境种子数据）
- 管理员（dev profile 固定口径）：`admin@hoe.com` / `Admin123!`
  - 创建方式（约定）：dev 环境启动时若不存在则自动创建（不依赖手工建号，便于 Reviewer 复现）
- 普通用户：走注册流程创建

### 推荐环境变量（示例）
- `SPRING_PROFILES_ACTIVE=dev`
- `JWT_SECRET=change-me`（仅 dev 可省略；非 dev 必须外部注入）
- `MYSQL_HOST=localhost` / `MYSQL_PORT=3306` / `MYSQL_DB=hoe` / `MYSQL_USER=hoe` / `MYSQL_PASSWORD=hoe` / `MYSQL_ROOT_PASSWORD=hoe_root`
- 邮件（MailHog）：
  - `MAIL_HOST=localhost`
  - `MAIL_PORT=1025`
  - `MAIL_WEB_PORT=8025`

### 常用命令（示例）
- 启动依赖：`docker compose up -d`
- 停止依赖：`docker compose down`
- 清库重来：`docker compose down -v`（会删除 MySQL volume）

## 依赖自检（建议先做）
- 查看容器状态：`docker compose ps`
- 等待 MySQL 就绪：`docker compose logs -f mysql`
- 检查 MySQL 端口可连：`nc -z 127.0.0.1 3306`（若端口冲突，改 `.env` 里的 `MYSQL_PORT`）
- 直接连 MySQL 验证账户：`mysql -h 127.0.0.1 -P 3306 -u hoe -phoe -e "SELECT 1;"`
- 打开 MailHog Web UI：`http://localhost:8025`（默认；可在 `.env` 里改 `MAIL_WEB_PORT`）

## 仓库结构概览（建议形态）
- `src/main/**`：后端业务代码（Spring Boot）
- `src/test/**`：后端测试（Domain/Application/Controller/集成测试）
- `docs/`：文档包入口（本目录）
- `frontend-customer/`：顾客端前端（建议独立工程）
- `frontend-admin/`：管理端前端（建议独立工程）

## 文档入口
- 架构与约束：[architecture.md](architecture.md)
- OpenAPI 契约基线：[openapi.yaml](openapi.yaml)（SoT；运行时对齐：可导出为 `docs/openapi.runtime.yaml`）
- API 契约：[api.md](api.md)
- 数据模型：[data-model.md](data-model.md)
- 质量门槛：[quality-gates.md](quality-gates.md)
