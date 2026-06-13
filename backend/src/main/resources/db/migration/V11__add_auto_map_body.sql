alter table simulation_template
    add column if not exists auto_map_body boolean not null default false;