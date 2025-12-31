# 部署（deploy）

这份文档的目标很简单：把 AtHoyinl's 跑起来，并且能在 5 分钟内做完一次可复检的冒烟。

配置权威来源：
- 环境变量模板：`.env.example`
- 演示/服务器一键部署：`docker-compose.prod.yml`
- 本地依赖（MySQL/MailHog）：`docker-compose.yml`

## 在线体验（demo）
- Customer：http://43.136.39.211/
- Admin：http://43.136.39.211/admin
- Swagger UI：http://43.136.39.211/swagger-ui.html
- 备注：目前仅提供 IP 访问（域名 `hooo.site` 尚未完成备案）。

## Profiles（dev / demo / prod）
- `dev`：本地开发口径；默认启用 seed + mock（可通过配置关闭）。
- `demo`：演示环境口径；默认启用 seed + mock（用于课程演示闭环）。
- `prod`(默认）：偏生产口径；seed 与 mock 默认关闭。

## VPS / Docker 部署（推荐：demo）
约定：服务器只部署 `main` 分支。

1) 拉取/更新代码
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
建议至少改这两项（demo/prod 都适用）：
- `JWT_SECRET`：JWT HS256 签名密钥，至少 32 字节（太短会启动失败）
- `MYSQL_ROOT_PASSWORD`：MySQL root 密码

演示环境常见补充：
- `SPRING_PROFILES_ACTIVE=demo`
- `APP_PUBLIC_BASE_URL=http://<VPS_IP>`（邮件里的“查看订单”链接会用它拼出来）

3) 启动
```bash
docker compose -f docker-compose.prod.yml pull
docker compose -f docker-compose.prod.yml up -d
docker compose -f docker-compose.prod.yml ps
```

4) 访问检查
- Customer：`http://<VPS_IP>/`
- Admin：`http://<VPS_IP>/admin/`
- Swagger：`http://<VPS_IP>/swagger-ui.html`

## 本地开发（dev）
1) 启动依赖（MySQL + MailHog）
```bash
docker compose up -d
```

2) 启动后端（JDK 21）
```bash
SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run
```

3) 启动前端（Node 20）
```bash
cd frontend-customer && npm install && npm run dev
cd frontend-admin && npm install && npm run dev
```

前端默认端口：Customer `http://localhost:5173`，Admin `http://localhost:5174`。
如果后端不在 `8080`，用 `VITE_PROXY_TARGET` 指向实际地址（见 `docs/configuration.md`）。

## 邮件（MailHog / 真实 SMTP）
邮件只在订单状态相关事件触发（例如支付成功、发货、确认收货）；注册/登录不会发邮件。

- 本地默认 MailHog：Web `http://localhost:8025`，SMTP `localhost:1025`
- 演示/集成建议接真实 SMTP：把 `.env` 里的 `MAIL_*` 换成供应商参数，并设置 `MAIL_FROM`

Outbox 为异步发送：主交易链路只写 `email_outbox`，发送失败会重试；因此你可能会看到 5–10 秒的延迟。

## 冒烟（最小集）
后端起来后，下面两条能过就说明“路由 + 反向代理 + Swagger”是通的：
```bash
curl -fsS http://127.0.0.1/api/v1/products > /dev/null
curl -fsS http://127.0.0.1/v3/api-docs.yaml > /dev/null
```

浏览器（demo）建议额外确认两点：
- `/checkout` 能渲染（不空白）
- `/orders/{orderNo}` 深链路：未登录先去登录，登录后能回跳；订单不存在有明确提示与返回商品页入口
