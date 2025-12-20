1. Architect：输入 {project_spec} + {frontend_choice}，输出架构/模块/数据模型/API 草案/MVP 与里程碑；你把关键决策沉淀到 docs/（架构文档、接口草案）。
2. Reviewer：评审 Architect 产物，给 PASS / PASS_WITH_CHANGES / FAIL + 必须修改项（P0/P1）+ 验证计划；先把 P0/P1 清掉再进入开发。
3. Backend：从里程碑挑一条闭环任务（如“登录→浏览→加购→下单→订单查询”），填 {repo_context}（关键目录/现状/约定）+ {task_details}，让它给 Plan/API/迁移/测试/回滚；再让它
   按你仓库实际落地。
4. Frontend：等后端契约稳定后再做同一条闭环页面，先对齐 API Contract Checklist；完成后交回 Reviewer 做一致性与回归检查。