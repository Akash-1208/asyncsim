package com.asyncsim.repository;

import com.asyncsim.entity.RunStatus;
import com.asyncsim.entity.SimulationRun;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SimulationRunRepository extends JpaRepository<SimulationRun, UUID> {

    @EntityGraph(attributePaths = "template")
    List<SimulationRun> findAllByOrderByStartedAtDesc();

    @EntityGraph(attributePaths = "template")
    List<SimulationRun> findByStatusOrderByStartedAtDesc(RunStatus status);

    @EntityGraph(attributePaths = "template")
    Optional<SimulationRun> findWithTemplateById(UUID id);

    @Modifying
    @Query("delete from SimulationRun r where r.template.id = :templateId")
    void deleteByTemplateId(UUID templateId);

    /**
     * F3 - Finds the most recent run of the named template whose
     * {@code extracted_variables} JSONB map contains a key equal to {@code varName}
     * with a value equal to {@code varValue}.
     *
     * <p>Uses a native PostgreSQL JSONB operator to efficiently query by variable value.
     */
    @Query(
        value = """
                SELECT r.*
                  FROM simulation_run r
                  JOIN simulation_template t ON r.template_id = t.id
                 WHERE t.name = :templateName
                   AND r.extracted_variables ->> :varName = :varValue
                 ORDER BY r.started_at DESC
                 LIMIT 1
                """,
        nativeQuery = true
    )
    Optional<SimulationRun> findLatestByTemplateNameAndVariable(
            @Param("templateName") String templateName,
            @Param("varName")      String varName,
            @Param("varValue")     String varValue
    );

    /**
     * F3 fallback - Finds the most recent run of the named template regardless
     * of variable values. Used when no match path/var is configured.
     */
    @Query(
        value = """
                SELECT r.*
                  FROM simulation_run r
                  JOIN simulation_template t ON r.template_id = t.id
                 WHERE t.name = :templateName
                 ORDER BY r.started_at DESC
                 LIMIT 1
                """,
        nativeQuery = true
    )
    Optional<SimulationRun> findLatestByTemplateName(@Param("templateName") String templateName);
}
