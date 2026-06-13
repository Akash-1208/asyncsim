alter table simulation_template
    add column if not exists trigger_path varchar(500);

alter table simulation_template
    add column if not exists wamp_endpoint varchar(200);

alter table simulation_template
    add column if not exists wamp_realm varchar(120);

alter table simulation_template
    add column if not exists wamp_topic varchar(200);

update simulation_template
set trigger_path = '/api/simulate/' || name
where trigger_path is null;

alter table simulation_template
    alter column trigger_path set not null;
