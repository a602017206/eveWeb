-- 首个服务器权威规则集。账本和事件只引用 version_code，不复制具体的数值定义。
INSERT INTO config_version (version_code, schema_code, definition, active, created_at)
VALUES ('rules-1', 'ruleset-v1', JSON_OBJECT('schemaVersion', 'ruleset-v1'), TRUE, UTC_TIMESTAMP(6))
ON DUPLICATE KEY UPDATE version_code = VALUES(version_code);
