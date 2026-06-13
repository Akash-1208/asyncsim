alter table simulation_run drop constraint simulation_run_template_id_fkey;

alter table simulation_run
    add constraint simulation_run_template_id_fkey
    foreign key (template_id)
    references simulation_template(id)
    on delete cascade;
