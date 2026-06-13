alter table callback_execution drop constraint callback_execution_step_id_fkey;

alter table callback_execution
    add constraint callback_execution_step_id_fkey
    foreign key (step_id)
    references callback_step(id)
    on delete cascade;
