# 配置说明（profiles / 环境变量）

本项目通过 **Spring Profile** 与 **环境变量**控制运行方式：本地开发、演示部署、以及默认/生产化配置。

## Spring Profiles
- `dev`：本地开发使用（便于快速跑通功能）
  - 会自动确保存在管理员账号（见仓库根目录 `README.md` 的“默认账号”）
  - 可启用“模拟支付确认”（用于演示闭环）
- `demo`：VPS/Docker 演示使用（推荐）
  - 目标：不用 `dev` 也能跑通“下单 → 模拟支付确认 → 发货 → 邮件/报表”
  - 部署方式见 `docs/deploy-docker.md`
- 默认/`prod`：上线部署使用
  - 必须禁用“模拟支付确认”
  - 不应自动创建管理员/子角色账号（避免公开环境产生越权风险）

## 环境变量（常用）
以下变量名与默认值以 `.env.example` 与 `docker-compose.prod.yml` 为准（Docker 部署时优先）。

### 必填（建议）
- `JWT_SECRET`：JWT 签名密钥（长随机串）
- `MYSQL_ROOT_PASSWORD`：MySQL root 密码（用于初始化）

### 数据库
- `MYSQL_HOST`、`MYSQL_PORT`
- `MYSQL_DB`
- `MYSQL_USER`、`MYSQL_PASSWORD`

### 邮件（演示默认使用 MailHog）
演示默认使用 MailHog；如需 **真实发送邮件**，将 `MAIL_HOST` 指向真实 SMTP 并配置鉴权与发件人信息。

- `APP_PUBLIC_BASE_URL`：邮件中“查看订单”链接的站点根地址（例如 `http://43.136.39.211`）
- `MAIL_HOST`、`MAIL_PORT`：后端连接的 SMTP 地址/端口（Docker 内默认 `MAIL_HOST=mailhog`；本机直跑后端时通常用 `MAIL_HOST=localhost`）
- `MAIL_USERNAME`、`MAIL_PASSWORD`：SMTP 账号密码（如不需要可留空）
- `MAIL_SMTP_AUTH`：是否启用 SMTP AUTH（`true|false`）
- `MAIL_SSL_ENABLE`：是否启用 SMTP SSL（implicit SSL，例如 465/部分厂商的 587）（`true|false`）
- `MAIL_STARTTLS_ENABLE`：是否启用 STARTTLS（`true|false`）
- `MAIL_FROM`：发件人地址（部分 SMTP 要求必须与账号/已验证域一致）
- `MAIL_SMTP_PORT`：MailHog 对宿主机暴露的 SMTP 端口（仅演示需要；与 `MAIL_PORT` 区分）
- `MAIL_WEB_PORT`：MailHog Web UI 端口（仅演示需要）

厂商配置参考：
- 不同邮件服务商对端口/加密方式要求不同（例如：有的使用 465 SSL，有的使用 587 implicit SSL 或 587 STARTTLS）。建议以服务商文档为准。
- 例如腾讯云 SMTP 配置说明可参考：
  - `https://cloud.tencent.com/document/product/1288/47454`

### 端口（Docker / VPS）
- `HTTP_PORT`：Nginx 对外端口（默认 80）
- `BACKEND_PORT`：后端容器端口（默认 8080）

## 配置建议
- 公网演示：优先使用同域部署（Nginx 统一静态托管 + `/api/` 反代），避免浏览器 CORS 配置复杂化（见 `docs/deploy-docker.md`）。

## demo/dev 账号（seed）
当 `app.seed.enabled=true`（默认在 `dev`/`demo` 打开）时：
- 管理员：`app.seed.admin-email` / `app.seed.admin-password`
- 子角色账号（默认创建；密码同 `admin-password`）：
  - `catalog@hoe.com`：`ROLE_STAFF_CATALOG`
  - `order@hoe.com`：`ROLE_STAFF_ORDER`
  - `analyst@hoe.com`：`ROLE_ANALYST`
  - 说明：本期 P0 仅启用上述 3 个子角色；营销相关角色与能力后续再引入
