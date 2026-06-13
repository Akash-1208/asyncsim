package com.asyncsim.repository;

import com.asyncsim.entity.CallbackExecution;
import com.asyncsim.entity.ExecutionStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface CallbackExecutionRepository extends JpaRepository<CallbackExecution, UUID> {
    @EntityGraph(attributePaths = "step")
    List<CallbackExecution> findByRun_IdOrderByScheduledAtAsc(UUID runId);

    long countByRun_Id(UUID runId);

    long countByRun_IdAndStatusNot(UUID runId, ExecutionStatus status);

    @Modifying
    @Query("delete from CallbackExecution e where e.run.template.id = :templateId")
    void deleteByTemplateId(UUID templateId);
}
