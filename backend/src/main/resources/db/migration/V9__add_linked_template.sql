alter table simulation_template
    add column if not exists depends_on_template  varchar(120),
    add column if not exists depends_on_match_path varchar(200),
    add column if not exists depends_on_match_var  varchar(120);