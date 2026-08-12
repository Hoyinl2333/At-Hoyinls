# 测试与验收（testing）

验证基线、冒烟步骤和可重复回归脚本的统一入口。

## 验证基线命令

```bash
# 启动依赖
docker compose up -d

# 后端测试
./mvnw -o test

# 后端本地运行
SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run

# Customer 前端
cd frontend-customer && npm install && npm run dev
cd frontend-customer && npm run build

# Admin 前端
cd frontend-admin && npm install && npm run dev
cd frontend-admin && npm run build

# 契约比对
BASE_URL=http://localhost:8080 scripts/export-openapi.sh
```

产品 Compose 的 profile 防回归检查：

```bash
docker compose -f docker-compose.prod.yml config \
  | grep -A1 SPRING_PROFILES_ACTIVE
```

预期仅显示 `SPRING_PROFILES_ACTIVE: prod`；仓库不再提供 `demo` profile。

## 最小冒烟（API）

后端启动后执行：

```bash
curl -fsS http://127.0.0.1/api/v1/products > /dev/null
curl -fsS http://127.0.0.1/v3/api-docs.yaml > /dev/null
```

## 浏览器最小冒烟

- `/checkout` 能渲染（不空白）
- `/orders/{orderNo}` 深链路：未登录先去登录，登录后能回跳；订单不存在有明确提示与返回商品页入口

## 端到端产品路径

注册或登录后，依次完成：
1. 商品浏览与搜索
2. 加入购物车
3. 下单（选择地址）
4. 支付确认（mock-confirm）
5. 管理端发货
6. 确认收货
7. 查看订单与物流状态

## 回归清单（P0）

### 地址
- 未登录访问地址接口 → 401
- 用户 A 不能访问用户 B 的地址 → 403
- CRUD + 默认地址唯一性
- 下单后订单详情展示地址快照

### 订单
- 状态时间线正确（CREATED → PAID → SHIPPED → COMPLETED）
- 确认收货仅 SHIPPED 可用，重复调用幂等
- 取消仅 CREATED 且仅本人订单可用；成功取消按订单项数量回补库存
- 默认 Mockito 服务测试验证顺序重试不二次回补、非法状态不回补，以及下单扣减/取消回补按 `productId` 升序调用；它不证明真实数据库锁竞争或事务回滚
- 真实 MySQL 并发与事务断言由下方显式集成测试复检，不属于默认 `./mvnw test` 结果

### RBAC
- 子角色 token 访问未授权接口 → 403
- 菜单与接口权限一致（看不到/点不到）

### 幂等
- 创建订单：重复提交返回同一订单（首次 201，重复 200）
- 创建支付单：按订单幂等
- 发货：按订单幂等
- 确认收货：重复调用 200

### 通知 Outbox
- 支付成功写入一条 `PAYMENT_SUCCEEDED`，重复确认不重复入队
- 首次发货写入一条 `ORDER_SHIPPED`，重复发货返回原 shipment 且不重复入队
- 首次确认收货写入一条 `ORDER_COMPLETED`，重复确认不重复入队
- 状态事务失败或回滚时，对应 Outbox 记录也不应存在

## CI 质量门禁

`.github/workflows/docker-build.yml` 在 `main` push 后先执行以下等价检查，全部成功才登录镜像仓库并构建、推送镜像：

```bash
./mvnw test
npm ci --prefix frontend-customer
npm run build --prefix frontend-customer
npm ci --prefix frontend-admin
npm run build --prefix frontend-admin
```

当前 CI 不启动 MySQL，因此不会运行 `OrderConcurrencyMySqlIT`；不能把默认 CI 结果当作数据库并发测试证据。

## MySQL 交易并发集成测试（显式运行）

该测试类使用真实 Spring 事务、MySQL InnoDB 行锁与 Flyway 表结构。类名以 `IT` 结尾且带环境变量门禁，默认 Maven/CI 不会执行，避免无 MySQL 环境必败。

```bash
docker compose up -d mysql
RUN_MYSQL_INTEGRATION_TESTS=true ./mvnw -o -Dtest=OrderConcurrencyMySqlIT test
```

执行前确保 `MYSQL_HOST`、`MYSQL_PORT`、`MYSQL_DB`、`MYSQL_USER`、`MYSQL_PASSWORD` 指向测试数据库；默认值与开发 Compose 一致。测试会创建带 `IT-` 前缀的隔离数据并在每例后清理。

可复检断言：

- 两线程同时取消同一 `CREATED` 订单：一个成功、一个状态冲突，库存只增加一次。
- 取消与支付确认同时竞争：最终只能是 `CANCELED + INIT + 已回补` 或 `PAID + SUCCESS + 未回补`。
- 两商品回补时第二个商品触发 MySQL `INT` 溢出：第一个商品更新和订单状态均回滚；该用例要求 MySQL strict SQL mode。

## Customer Quiet Commerce 回归

启动后端与 Customer 前端后，分别在 `360 / 768 / 1024 / 1440px` 视口复检：

1. 首页 `/`：Hoyi 卡通 Hero 突破内容容器并铺满宽度，但不占满首屏，桌面约为原满首屏高度的 70% 并能露出下方精选区；透明封面与 `#FDF7E7` 网页舞台之间不得出现矩形色差，图形上下留白视觉对称，`At Hoyinl's` 字标垂直居中且三个角色完整显示。唯一“探索商品”圆角入口与字标右下缘对齐，不显示“本季精选”“为日常，精选更轻的科技”“少一点选择，多一点笃定”或“少而精，刚刚好”。移动端允许留白但不得裁切或遮挡字标；下方最多三件真实商品可见，空或 API 失败时有明确状态，商品卡进入 API 返回 ID 的详情。
2. 探索 `/products`：页面只有一处主搜索框；输入关键词、切换价格排序、前后翻页后，`q / sort / page` 与 URL 同步，刷新和浏览器前进/后退仍保持结果；真实数据返回后，商品卡以淡入和轻微上浮依次入场，不缩放；整张商品卡可用 Tab 聚焦并回车进入详情。
3. 探索异常态：无结果时可清除搜索；API 失败时可重试；只显示真实低库存、无货或下架状态，不显示虚构分类、评分、参考价、正常库存承诺、配送承诺或卡片加购。
4. 匿名详情 `/products/{id}`：未登录可直接查看；点击“加入购物袋”或“立即购买”才进入登录，URL 带当前详情 `redirect`，登录后回到原详情。
5. 详情购买：数量不能小于 1 或超过真实库存；无货/下架禁用购买；加入后购物袋 badge 反映真实数量；“立即购买”在加入成功后进入结算。
6. 导航与无障碍：探索页顶栏不重复搜索入口；“精选”仅在 `/#featured` 激活，进入 `/products` 时不得与“探索”同时常亮；品牌、探索、精选、服务、账户、购物袋键盘可达；焦点清晰；页面路由切换不播放进出动画，开启 `prefers-reduced-motion` 后商品卡错峰与其他非必要动效立即结束；所有目标视口无横向溢出。
7. 登录 `/login`：登录与注册提交按钮位于表单右侧；hover、鼠标按下及请求 loading 均有可辨识反馈，loading 期间重复点击不会发出第二次请求。

用户可见文案可信度扫描（限定 Vue 模板常见展示模式；内部实现允许使用
`crypto.randomUUID()` 生成幂等键，但不得向用户展示 UUID 或请求头名称）：

```bash
rg -n '参考价|Prime|支付单：|模拟支付确认|创建支付单|label="(CREATED|PAID|SHIPPED|COMPLETED|CANCELED)"|\{\{\s*(order|payment|shipment)\.status\s*\}\}' \
  frontend-customer/src/views
```

预期：无命中。若命中，应确认内容是否实际渲染给用户，并在合并 Gate 前清除技术状态码、支付单号或模拟支付术语。

## 关键日志

排查问题时按以下字段追踪：
- `X-Trace-Id`（请求 header 和响应 body 均有）
- 订单号（`orderNo`）
- 支付号（`paymentNo`）
- 用户 ID

## 缺失的验证

无法运行的验证必须说明原因，不得伪造测试通过。冷缓存场景参考 `agent/workflow.md` 的 Codex CLI / CI 冷缓存说明。
