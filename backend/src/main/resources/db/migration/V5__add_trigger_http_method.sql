alter table simulation_template
    add column if not exists trigger_http_method varchar(20) not null default 'POST';
