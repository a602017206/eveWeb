# 星海纪元 MVP Implementation Plan

> **For Claude:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** 构建可游玩的中文文字版太空沙盒 MVP：星图、航行、文本战斗、市场和持久化。

**Architecture:** Vue 3 以 Pinia 保存客户端状态，Three.js 只绘制按 sector 流式加载的星图，DOM 提供 HUD。Spring Boot 4 模块化单体权威结算命令，以 MySQL 为账本、Redis 为缓存和短锁，并通过 Outbox 推送事件。

**Tech Stack:** Vue 3, TypeScript, Vite, Three.js, Pinia, JDK 21, Spring Boot 4, MyBatis-Plus, MySQL 8, Redis 7, JUnit 5, Vitest, Playwright.

---

### Task 1: 初始化全栈骨架与契约

**Files:**
- Create: `frontend/`, `backend/`, `contracts/openapi/game-api.yaml`, `infra/docker-compose.yml`
- Test: `backend/.../HealthApiTest.java`, `frontend/src/api/contracts.spec.ts`

**Step 1:** 写失败测试，断言 `/api/v1/health` 和 OpenAPI 客户端可用。
**Step 2:** 运行 `./mvnw test` 与 `npm run test`，确认失败原因是骨架缺失。
**Step 3:** 最小化实现健康端点、统一错误体、OpenAPI codegen 脚本和本地 MySQL/Redis。
**Step 4:** 重跑测试，预期 PASS。
**Step 5:** 提交 `chore: scaffold text space sandbox`。

### Task 2: 权威航行与星图读取

**Files:**
- Create: `backend/.../universe`, `backend/.../navigation`, `frontend/src/renderer/star-map`, `frontend/src/stores/navigation.ts`
- Test: `NavigationCommandServiceTest.java`, `navigation.spec.ts`, `e2e/navigation.spec.ts`

**Step 1:** 写失败测试：同一个 `commandId` 重放不二次扣燃料；区域查询只返回请求 sector。
**Step 2:** 运行后端测试并确认失败。
**Step 3:** 实现星系种子、航线评分、事务/幂等回执、sector API；实现 Three.js instancing、拖拽缩放和 DOM 选中态。
**Step 4:** 添加 Playwright：选星、比较路线、确认跃迁。
**Step 5:** 全量测试通过后提交 `feat: add authoritative navigation map`。

### Task 3: 舰船拟合与文本战斗

**Files:**
- Create: `backend/.../ship`, `backend/.../combat`, `frontend/src/features/combat`, `contracts/schemas/combat-event.json`
- Test: `CombatResolutionServiceTest.java`, `combat.store.spec.ts`, `e2e/combat.spec.ts`

**Step 1:** 写失败用例：能量不足不触发模块、伤害依序穿透三层耐久、重复 command 不重复掉落。
**Step 2:** 运行并确认失败。
**Step 3:** 最小实现船体/模块校验、6 秒回合结算、可解释事件日志与战斗抽屉。
**Step 4:** 运行单测和浏览器流程；截图核对 HUD 覆盖率。
**Step 5:** 提交 `feat: add fitted ships and text combat`。

### Task 4: 市场、合同与持久化

**Files:**
- Create: `backend/.../market`, `backend/.../contract`, `infra/migrations`, `frontend/src/features/market`
- Test: `MarketOrderServiceTest.java`, `ContractDeliveryServiceTest.java`, `e2e/market.spec.ts`

**Step 1:** 写失败用例：资产不足、库存不足、并发买单与订单成交各自原子。
**Step 2:** 运行并确认失败。
**Step 3:** 实现迁移、账本事务、NPC 做市、合同交付与前端抽屉。
**Step 4:** 重启服务后验证资产/库存一致，重跑所有测试。
**Step 5:** 提交 `feat: add market and contracts`。

### Task 5: i18n、AI 端口与试玩门禁

**Files:**
- Create: `frontend/src/locales/zh-CN`, `frontend/src/locales/en-US`, `backend/.../ai/NarrativeAssistantPort.java`, `e2e/smoke.spec.ts`
- Test: `NarrativeAssistantPortTest.java`, `i18n.spec.ts`, `e2e/responsive.spec.ts`

**Step 1:** 写失败测试：缺失 locale key 被构建拦截；AI adapter 无法执行资产命令。
**Step 2:** 运行并确认失败。
**Step 3:** 实现 locale 校验、默认中文、禁用默认 AI adapter、审计数据结构、Playwright 截图基线。
**Step 4:** 在 1440×900、390×844 运行试玩清单并审阅截图。
**Step 5:** 提交 `feat: add i18n ai boundary and playtest gate`。
