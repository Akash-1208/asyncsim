create table simulation_template (
    id uuid primary key,
    name varchar(120) not null unique,
    description text,
    delivery_mode varchar(20) not null,
    target_url varchar(500),
    ws_topic varchar(200),
    trigger_path varchar(500),
    wamp_endpoint varchar(200),
    wamp_realm varchar(120),
    wamp_topic varchar(200),
    trigger_http_method varchar(20) not null default 'POST',
    variable_mappings jsonb not null default '[]'::jsonb,
    imm_response_status integer not null default 202,
    imm_response_body text,
    created_at timestamp not null
);

create table callback_step (
    id uuid primary key,
    template_id uuid not null references simulation_template(id) on delete cascade,
    step_order integer not null,
    delay_seconds integer not null,
    payload_template text not null,
    failure_mode varchar(30) not null,
    failure_config jsonb not null default '{}'::jsonb,
    constraint uq_callback_step_order unique (template_id, step_order)
);

create table simulation_run (
    id uuid primary key,
    template_id uuid not null references simulation_template(id) on delete cascade,
    status varchar(20) not null,
    started_at timestamp not null,
    completed_at timestamp,
    extracted_variables jsonb not null default '{}'::jsonb,
    raw_request_payload text not null
);

create table callback_execution (
    id uuid primary key,
    run_id uuid not null references simulation_run(id) on delete cascade,
    step_id uuid not null references callback_step(id) on delete cascade,
    scheduled_at timestamp not null,
    fired_at timestamp,
    status varchar(20) not null,
    response_code integer,
    fired_payload text
);

create index idx_callback_step_template on callback_step(template_id);
create index idx_simulation_run_status on simulation_run(status);
create index idx_callback_execution_run on callback_execution(run_id);
