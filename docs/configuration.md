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
- `MAIL_HOST`、`MAIL_PORT`：SMTP 连接信息
- `MAIL_WEB_PORT`：MailHog Web UI 端口（仅演示需要）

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
  - `marketing@hoe.com`：`ROLE_STAFF_MARKETING`
