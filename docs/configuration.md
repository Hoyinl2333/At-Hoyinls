# 配置说明（configuration）

环境变量、profile、端口等配置的统一入口。

## Profiles（dev / prod）

| Profile | 用途 | Seed | Mock |
|---|---|---|---|
| `dev` | 本地开发 | 默认启用 | 默认启用 |
| `prod` | 产品部署 | 禁用 | 禁用 |

## 环境变量

环境变量模板见 `.env.example`。核心变量：

| 变量 | 说明 |
|---|---|
| `JWT_SECRET` | JWT HS256 签名密钥，至少 32 字节（太短启动失败） |
| `MYSQL_ROOT_PASSWORD` | MySQL root 密码 |
| `BACKEND_PORT` | 后端端口（默认 8080） |
| `APP_PUBLIC_BASE_URL` | 公开访问地址（邮件链接拼装用） |
| `MAIL_HOST`/`MAIL_PORT`/`MAIL_FROM` | SMTP 配置（本地默认 MailHog，产品部署接真实 SMTP） |
| `APP_SEED_ADMIN_EMAIL`/`APP_SEED_ADMIN_PASSWORD` | 开发种子账号 |

`docker-compose.prod.yml` 将 `SPRING_PROFILES_ACTIVE` 固定为 `prod`，避免服务器 `.env` 误开开发 seed 或 mock 能力。本地后端使用命令行显式指定 `SPRING_PROFILES_ACTIVE=dev`。

## 前端代理

前端默认端口：Customer `http://localhost:5173`，Admin `http://localhost:5174`。

如果后端不在 `8080`，设置环境变量：
```bash
VITE_PROXY_TARGET=http://localhost:<port>
# 或
VITE_API_BASE_URL=http://localhost:<port>
```

## 邮件

- 本地默认 MailHog：Web `http://localhost:8025`，SMTP `localhost:1025`
- 邮件仅在订单状态事件触发：支付成功（`PAYMENT_SUCCEEDED`）、发货（`ORDER_SHIPPED`）、确认收货（`ORDER_COMPLETED`）；注册/登录不发邮件
- 三类事件都在对应业务事务内写入 Outbox；重复状态操作不会重复入队
- Outbox 异步发送，主交易只写 `email_outbox`，有 5-10 秒延迟

## Mock 能力边界

仅在 `dev` 且 `app.mock.enabled=true` 时可用的能力：
- 模拟支付确认（`POST /api/v1/payments/{paymentNo}/mock-confirm`）
