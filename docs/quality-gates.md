# 质量门槛与验收清单（Reviewer）

## 受众
- Reviewer：按 P0/P1 快速验收与打分
- Backend/Frontend：作为 DoD 与回归清单

## P0（必须满足）
1) 闭环可演示（MVP）
- 走通：注册/登录 → 浏览商品 → 加购 → 下单 → 模拟支付成功 → 管理端发货 → 用户看到状态 → MailHog 收到“已发货”邮件 → 报表有数据

2) 可一键启动（至少依赖可一键起）
- 依赖启动：`docker compose up -d`

## 环境自检（必须可复现）
- `docker compose ps` 显示 mysql/mailhog 为 running（mysql 健康检查通过更佳）
- MySQL 可连：`nc -z 127.0.0.1 3306` 或 `mysql -h 127.0.0.1 -P 3306 -u hoe -phoe -e "SELECT 1;"`
- MailHog UI 可打开：`http://localhost:8025`（默认；可在 `.env` 改 `MAIL_WEB_PORT`）
- 文档明确：端口、环境变量（对齐 `docker-compose.yml` / `.env`）、默认账号（管理员）、演示步骤
- 测试在 JDK 25+ 稳定：`pom.xml` 已为 surefire 固化 `-Djdk.attach.allowAttachSelf=true -XX:+EnableDynamicAgentLoading`（避免 Mockito/ByteBuddy 自附加失败）

3) 鉴权与权限边界清晰
- `/api/v1/admin/**` 必须 `ROLE_ADMIN`
- `mock-confirm` 仅 dev profile 启用，生产必须禁用
- 【红线】越权不可支付：用户 A 不能对用户 B 的 payment 调用 `mock-confirm`（必须 403）
- HTTP 状态码口径：401/403/400/409/500 映射与响应 envelope 必须符合 `docs/api.md`

4) 数据一致性可验证
- 库存不为负（并发下单测试或至少单测覆盖扣库存逻辑）
- 支付回调幂等（重复调用不重复改状态）
- 订单状态机不可跳转（非法流转返回 `BIZ_ORDER_STATE_INVALID`）
- 支付创建幂等（P0）：重复调用 `POST /payments` 返回同一支付单（200），不重复创建
- 发货幂等（P0）：重复调用 `POST /admin/orders/{orderNo}/ship` 返回同一发货单（200），不重复创建/不重复改状态

5) 自动化测试
- Domain 核心（状态机/幂等/扣库存）单测存在且可运行
- 至少有一条集成测试覆盖关键路径（可分段）：创建订单→支付→发货

## 默认账号（P0：可按文档复现）
- dev 管理员：以 `docs/index.md` 口径为准（账号/密码必须确定且可登录）

## P1（加分项）
- 集成测试使用 Testcontainers(MySQL)，减少 H2 差异风险
- 结构化日志（traceId 贯穿），关键业务事件有日志
- 报表口径清晰且有用例（只统计已支付口径）
- 文档齐全且一致：接口枚举/错误码与实现对齐
- 安全：无明文密码/密钥提交；配置通过 env 注入

## DoD（Definition of Done）
- 功能完成 + 对应测试通过 + 文档同步更新（API/数据模型/质量门槛）
- 新增表必须有迁移脚本（Flyway 建议）
- 新增枚举/错误码必须同步 `docs/api.md`

## 发布/回滚（课程演示版）
- 发布：构建并启动（依赖 Docker，服务可本地/容器化）
- 回滚：
  - 代码回滚到上一版本
  - 数据回滚：课程场景允许 `docker compose down -v` 重置（需在演示前确认可接受）
