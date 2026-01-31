-- 샘플 계정 데이터
INSERT OR IGNORE INTO accounts (account_key, email, status, created_at, updated_at)
VALUES
    ('user001', 'user001@example.com', 'ACTIVE', datetime('now'), datetime('now')),
    ('user002', 'user002@example.com', 'ACTIVE', datetime('now'), datetime('now')),
    ('user003', 'user003@example.com', 'DELETED', datetime('now'), datetime('now')),
    ('apple-user', 'apple@example.com', 'APPLE_DELETED', datetime('now'), datetime('now'));

-- 샘플 이벤트 데이터
INSERT OR IGNORE INTO events (event_id, event_type, payload, status, created_at, processed_at, error_message)
VALUES
    ('sample-event-001', 'EMAIL_FORWARDING_CHANGED', '{"eventType":"EMAIL_FORWARDING_CHANGED","accountKey":"user001","data":{"email":"user001@example.com"}}', 'DONE', datetime('now'), datetime('now'), NULL),
    ('sample-event-002', 'ACCOUNT_DELETED', '{"eventType":"ACCOUNT_DELETED","accountKey":"user003","data":{}}', 'DONE', datetime('now'), datetime('now'), NULL),
    ('sample-event-003', 'APPLE_ACCOUNT_DELETED', '{"eventType":"APPLE_ACCOUNT_DELETED","accountKey":"apple-user","data":{}}', 'DONE', datetime('now'), datetime('now'), NULL),
    ('sample-event-fail', 'EMAIL_FORWARDING_CHANGED', '{"eventType":"EMAIL_FORWARDING_CHANGED","accountKey":"unknown","data":{}}', 'FAILED', datetime('now'), datetime('now'), 'Email not provided in data');
