alter table simulation_template
    add column if not exists assertions              jsonb   not null default '[]'::jsonb,
    add column if not exists assertion_failure_status integer not null default 400,
    add column if not exists assertion_failure_body  text;