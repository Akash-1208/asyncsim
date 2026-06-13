package com.asyncsim.dto;

import com.asyncsim.entity.ExecutionStatus;
import com.asyncsim.entity.RunStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class RunDtos {
    private RunDtos() {
    }

    public record TriggerResult(
            UUID runId,
            int stepsScheduled,
            int immediateStatus,
            String immediateBody
    ) {
    }

    public record RunSummary(
            UUID id,
            String templateName,
            RunStatus status,
            LocalDateTime startedAt,
            LocalDateTime completedAt
    ) {
    }

    public record RunDetail(
            UUID id,
            String templateName,
            RunStatus status,
            LocalDateTime startedAt,
            LocalDateTime completedAt,
            Map<String, Object> extractedVariables,
            String rawRequestPayload,
            List<ExecutionDetail> executions
    ) {
    }

    public record ExecutionDetail(
            UUID id,
            UUID stepId,
            int stepOrder,
            LocalDateTime scheduledAt,
            LocalDateTime firedAt,
            ExecutionStatus status,
            Integer responseCode,
            String firedPayload
    ) {
    }
}
