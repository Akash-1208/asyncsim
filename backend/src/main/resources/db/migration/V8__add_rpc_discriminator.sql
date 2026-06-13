alter table simulation_template
    add column if not exists rpc_discriminator_path  varchar(200),
    add column if not exists rpc_discriminator_value varchar(200);