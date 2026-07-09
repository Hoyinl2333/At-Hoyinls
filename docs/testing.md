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
- 取消仅 CREATED 可用

### RBAC
- 子角色 token 访问未授权接口 → 403
- 菜单与接口权限一致（看不到/点不到）

### 幂等
- 创建订单：重复提交返回同一订单（首次 201，重复 200）
- 创建支付单：按订单幂等
- 发货：按订单幂等
- 确认收货：重复调用 200

## 关键日志

排查问题时按以下字段追踪：
- `X-Trace-Id`（请求 header 和响应 body 均有）
- 订单号（`orderNo`）
- 支付号（`paymentNo`）
- 用户 ID

## 缺失的验证

无法运行的验证必须说明原因，不得伪造测试通过。冷缓存场景参考 `agent/workflow.md` 的 Codex CLI / CI 冷缓存说明。
