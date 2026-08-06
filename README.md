# 星海纪元

## 本地启动

1. 启动基础设施：`docker compose -f infra/compose/docker-compose.yml up -d`。
2. 后端：先执行 `export JAVA_HOME=$(/usr/libexec/java_home -v 21)`，再运行 `cd backend && mvn spring-boot:run`。
3. 前端：使用 Node.js 22，运行 `cd frontend && npm install && npm run dev`。
4. 打开前端后从 `/login` 走呼号登记 → 选角 → 跃迁过场 → `/universe` 星图（需后端提供 `/api/v1/universe/*`）。

## 验证

- 后端：`cd backend && mvn test`
- 前端：`cd frontend && npm run test`
