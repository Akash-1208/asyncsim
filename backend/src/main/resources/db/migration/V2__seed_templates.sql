insert into simulation_template (
    id,
    name,
    description,
    delivery_mode,
    target_url,
    ws_topic,
    variable_mappings,
    imm_response_status,
    imm_response_body,
    created_at
) values
(
    '10000000-0000-0000-0000-000000000001',
    'sample-http-vendor',
    'HTTP callback sample template',
    'HTTP',
    'http://localhost:8081/api/callback',
    null,
    '[{"name":"taskId","jsonPath":"$.taskId"},{"name":"container","jsonPath":"$.container"}]'::jsonb,
    202,
    '{ "taskId": "{{taskId}}", "accepted": true }',
    now()
),
(
    '10000000-0000-0000-0000-000000000002',
    'rockrich-agv',
    'WebSocket AGV mission event sample',
    'WEBSOCKET',
    null,
    '/topic/missions',
    '[{"name":"taskId","jsonPath":"$.taskId"},{"name":"container","jsonPath":"$.container"}]'::jsonb,
    202,
    '{ "taskId": "{{taskId}}", "accepted": true }',
    now()
);

insert into callback_step (
    id,
    template_id,
    step_order,
    delay_seconds,
    payload_template,
    failure_mode,
    failure_config
) values
(
    '20000000-0000-0000-0000-000000000001',
    '10000000-0000-0000-0000-000000000001',
    1,
    2,
    '{ "taskId": "{{taskId}}", "status": "ACCEPTED" }',
    'NONE',
    '{}'::jsonb
),
(
    '20000000-0000-0000-0000-000000000002',
    '10000000-0000-0000-0000-000000000001',
    2,
    10,
    '{ "taskId": "{{taskId}}", "status": "COMPLETED" }',
    'NONE',
    '{}'::jsonb
),
(
    '20000000-0000-0000-0000-000000000003',
    '10000000-0000-0000-0000-000000000002',
    1,
    2,
    '{ "taskId": "{{taskId}}", "action": "ACCEPTED", "container": "{{container}}" }',
    'NONE',
    '{}'::jsonb
),
(
    '20000000-0000-0000-0000-000000000004',
    '10000000-0000-0000-0000-000000000002',
    2,
    10,
    '{ "taskId": "{{taskId}}", "action": "STARTED", "container": "{{container}}" }',
    'NONE',
    '{}'::jsonb
),
(
    '20000000-0000-0000-0000-000000000005',
    '10000000-0000-0000-0000-000000000002',
    3,
    60,
    '{ "taskId": "{{taskId}}", "action": "COMPLETED", "container": "{{container}}" }',
    'NONE',
    '{}'::jsonb
);
