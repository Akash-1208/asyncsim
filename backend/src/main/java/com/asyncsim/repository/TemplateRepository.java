package com.asyncsim.repository;

import com.asyncsim.entity.SimulationTemplate;
import com.asyncsim.entity.TriggerHttpMethod;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;
import java.util.UUID;

public interface TemplateRepository extends JpaRepository<SimulationTemplate, UUID> {
    boolean existsByName(String name);

    @Query("select t from SimulationTemplate t left join fetch t.steps where t.id = :id")
    Optional<SimulationTemplate> findWithStepsById(@Param("id") UUID id);

    @Query("select t from SimulationTemplate t left join fetch t.steps where t.name = :name")
    Optional<SimulationTemplate> findWithStepsByName(@Param("name") String name);

    @Query("select distinct t from SimulationTemplate t left join fetch t.steps where t.triggerHttpMethod = :method")
    List<SimulationTemplate> findWithStepsByTriggerHttpMethod(@Param("method") TriggerHttpMethod method);
}
