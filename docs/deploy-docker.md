# Docker 部署（VPS｜demo profile）

目标：在 VPS 上通过 Docker Compose 启动演示环境（Customer + Admin + API + MySQL + MailHog），并可通过浏览器访问。

## 访问入口
- Customer：`http://<VPS_IP>/`
- Admin：`http://<VPS_IP>/admin/`
- Swagger UI：`http://<VPS_IP>/swagger-ui.html`（Nginx 反代到后端）
- MailHog：`http://<VPS_IP>:8025`（演示用）

## 安全说明
- `demo`：允许 seed 管理员 + mock 支付确认（课程演示用）。
- `prod`/默认：必须禁用 mock 支付确认、必须禁用自动 seed（避免公开环境越权风险）。
- 默认只配置 HTTP（80）。如果服务器开放了 443，但未配置证书/HTTPS，浏览器访问 `https://<VPS_IP>` 会失败。

## 前置条件（服务器）
### 端口
- 必须：`80`
- 可选：`8025`（MailHog）
- 可选：`8080`（直连后端；非必须）
- 不建议：`3306` 对公网开放（尽量只内网）

### 依赖
- Docker + Docker Compose Plugin（`docker compose`）
- Git

## 部署步骤
在服务器上执行：

1) 拉代码
```bash
git clone https://github.com/Hoyinl2333/ho-ecommerce.git
cd ho-ecommerce
```

说明（强约束）：
- **服务器只允许部署 `main` 分支**：不要在服务器上 checkout/部署任何 `feat/*` 分支。
- 代码只用于获取 `docker-compose.prod.yml` 与 `.env.example`；镜像由 GitHub Actions 构建并推送到 Docker Hub。

2) 配置环境变量
```bash
cp .env.example .env
nano .env
```
必填：
- `JWT_SECRET`（建议使用长随机串）
- `MYSQL_ROOT_PASSWORD`

推荐：
- `SPRING_PROFILES_ACTIVE=demo`

3) 拉取镜像并启动（推荐：不在服务器构建）
```bash
git fetch origin
git checkout main
git pull --ff-only

docker compose -f docker-compose.prod.yml pull
docker compose -f docker-compose.prod.yml up -d
docker compose -f docker-compose.prod.yml ps
```

GitHub Actions 说明：
- 合并到 `main` 后会触发构建与推送镜像；部署前确保对应 workflow 已成功。
- 如需强制更新：先 `docker compose pull`，再 `docker compose up -d`（不要 `--build`）。

## 验证与排障（最小集）
1) 确认容器状态
```bash
docker compose -f docker-compose.prod.yml ps
```
预期：`mysql` / `backend` / `nginx` / `mailhog` 都是 `Up`。

2) 在服务器本机发起请求（排除公网/防火墙因素）
```bash
curl -I http://127.0.0.1/ | head
curl -I http://127.0.0.1/swagger-ui.html | head
```
预期：第一条返回 `200`；第二条通常返回 `302`（跳转到 `/swagger-ui/index.html`）。

3) 查看日志
```bash
docker logs --tail=200 hoe-nginx
docker logs --tail=200 hoe-backend
```

## 服务器“干净状态”检查（部署前必须）
```bash
cd ~/ho-ecommerce
git branch --show-current
git status --porcelain
```
预期：
- 当前分支为 `main`
- `git status --porcelain` 无输出（仓库干净；允许存在 `.env` 等 gitignored 文件）

## 回滚/清理（课程演示用）
- 停止并保留数据：
```bash
docker compose -f docker-compose.prod.yml down
```
- 停止并清库重来（会丢数据）：
```bash
docker compose -f docker-compose.prod.yml down -v
```

## Nginx 路由约定
- `/`：Customer SPA
- `/admin/`：Admin SPA
- `/api/**`：反代到后端
- `/swagger-ui.html`、`/swagger-ui/*`、`/v3/api-docs`：反代到后端
