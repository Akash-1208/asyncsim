update simulation_template
set trigger_path = '/' || name
where trigger_path = '/api/simulate/' || name;
