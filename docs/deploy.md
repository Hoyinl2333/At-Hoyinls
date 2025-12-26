# 部署与配置（deploy / env）

本项目以 `.env.example` 与 `docker-compose.prod.yml` 作为部署配置的权威来源（按需覆盖 `.env`）。

## 在线体验（demo）
- Customer：`http://43.136.39.211/`
- Admin：`http://43.136.39.211/admin/`
- Swagger UI：`http://43.136.39.211/swagger-ui.html`
- 说明：站点域名 `hooo.site` 尚未完成备案，目前仅支持通过 IP 访问；但域名已可用于发件人地址域

## Profiles（dev / demo / prod）
- `dev`：本地开发与联调（允许 seed / mock）
- `demo`：演示部署（允许 seed / mock）
- 默认/`prod`：生产化默认（必须禁用 seed / mock）

## VPS / Docker 部署（推荐：demo）
服务器只部署 `main` 分支。

1) 拉取代码
```bash
git clone https://github.com/Hoyinl2333/ho-ecommerce.git
cd ho-ecommerce
git checkout main
git pull --ff-only
```

2) 配置环境变量
```bash
cp .env.example .env
nano .env
```
必填：
- `JWT_SECRET`
- `MYSQL_ROOT_PASSWORD`

推荐：
- `SPRING_PROFILES_ACTIVE=demo`

3) 启动
```bash
docker compose -f docker-compose.prod.yml pull
docker compose -f docker-compose.prod.yml up -d
docker compose -f docker-compose.prod.yml ps
```

## 邮件（MailHog / 真实 SMTP）
邮件仅在订单状态相关事件触发（如支付成功/发货/完成）；注册/登录不会发送邮件。

本地/小测试：使用 MailHog（默认）。

演示/集成：配置真实 SMTP（例如腾讯云）。变量以 `.env.example` 为准，常用项：
- `APP_PUBLIC_BASE_URL`：邮件内“查看订单”链接站点根地址（demo 用 `http://43.136.39.211`）
- `MAIL_HOST`、`MAIL_PORT`
- `MAIL_USERNAME`、`MAIL_PASSWORD`
- `MAIL_SMTP_AUTH`（`true|false`）
- `MAIL_STARTTLS_ENABLE`（`true|false`）
- `MAIL_SSL_ENABLE`（`true|false`，implicit SSL，常见 465）
- `MAIL_FROM`（例如 `athoyinls@noreply.hooo.site`）

不同厂商对端口与加密方式要求不同，以厂商文档为准：腾讯云 SMTP 配置参考 https://cloud.tencent.com/document/product/1288/47454

## 冒烟（最小集）
```bash
curl -I http://127.0.0.1/ | head
curl -I http://127.0.0.1/swagger-ui.html | head
```

浏览器（demo）：
- `/checkout` 页面可正常渲染（非空白）
- 订单深链路 `/orders/{orderNo}`：未登录跳转登录并回跳；订单不存在有提示与 CTA

