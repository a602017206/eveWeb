# 星海纪元（Starsea Chronicle）

## 项目概述（Project Overview）

中文文字版太空沙盒网页游戏：玩家驾驶飞船在一张可无限缩放的星图上探索、采集、贸易、接单、拟合舰船并进行可读的文本化战斗。它吸收太空沙盒的“风险—收益—社会分工”精神，不使用任何 EVE 的名称、阵营、剧情、美术或数值资产。

## 技术栈（Tech Stack）

- Frontend：Vue 3、TypeScript、Vite、Pinia、Vue Router、Three.js。
- Backend：JDK 21、Spring Boot 4、MyBatis-Plus、MySQL 8、Redis 7、WebSocket/SSE。
- Future AI：Spring AI Port + provider adapters；默认关闭且须工具白名单与审计。

## 目标结构（Project Structure）

```text
frontend/     # Vue 客户端；renderer 与 UI 分离
backend/      # Spring Boot 模块化单体；领域状态权威结算
contracts/    # OpenAPI、事件 schema、共享枚举生成源
docs/         # 按类别和时间戳归档的设计、测试、计划
infra/        # Docker、数据库迁移、观测配置
```

## 核心概念（Core Concepts）

- `Universe`：星系与星门构成的有向图；客户端只加载视窗及邻域。
- `Command`：玩家意图，带 `commandId` 幂等键；服务端验证并产生 `DomainEvent`。
- `Snapshot`：可存档的角色、舰船、库存、位置与任务状态；不含渲染对象。
- `Risk`：安保等级、NPC 威胁、玩家冲突与货运价值共同决定。

## 常见任务（Common Tasks）

- 新系统：先补 `docs/design/` 的规则与边界，再定义 contracts、后端测试/实现，最后前端状态/UI/渲染。
- 新文案：只用 i18n key；中文为 source locale，同时提供英文占位翻译。
- AI 功能：实现 `NarrativeAssistantPort`，由服务端鉴权、限流、脱敏、审计；AI 输出只能是建议或候选文本。

详细约束以 `AGENTS.md` 与 `docs/governance/20260803_1400_规范_文档与命名约定.md` 为准。
