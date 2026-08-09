# Playwright smoke（需本机起前后端后执行）

```bash
cd frontend
npx --yes playwright install chromium
npx --yes playwright test --config=playwright.config.ts
```

用例目标：

1. 登录→选角→星图挂载（`data-testid=universe-page`）
2. 桌面 1440×900 / 移动 390×844 截图，HUD 不遮挡星图中心
3. 发布门禁演示按钮返回 AI_DISABLED
