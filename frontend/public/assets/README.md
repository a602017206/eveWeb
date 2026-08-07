# 贴图落盘说明

把外部生成的贴图按文件名放入本目录树（勿改名）：

```text
frontend/public/assets/textures/sky/
frontend/public/assets/textures/star-map/
frontend/public/assets/portraits/ships/
frontend/public/assets/portraits/structures/
frontend/public/assets/markers/ships/
frontend/public/assets/markers/structures/
frontend/public/assets/icons/...
frontend/public/brand/
frontend/public/icons/
```

路径与提示词见：

- `docs/ui/20260807_1115_设计_星空建筑舰船贴图总体规划.md`
- `docs/ui/20260807_1112_设计_贴图需求与生成提示词.md`

代码通过 `frontend/src/assets/manifest/art-manifest.ts` 引用；缺失自动回退。
