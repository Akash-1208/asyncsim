package com.asyncsim.service;

import com.asyncsim.dto.RunDtos.ExecutionDetail;
import com.asyncsim.dto.RunDtos.RunDetail;
import com.asyncsim.dto.RunDtos.RunSummary;
import com.asyncsim.entity.RunStatus;
import com.asyncsim.entity.SimulationRun;
import com.asyncsim.repository.CallbackExecutionRepository;
import com.asyncsim.repository.SimulationRunRepository;
import com.asyncsim.scheduler.SimulationScheduler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class RunService {
    private static final Logger log = LoggerFactory.getLogger(RunService.class);

    private final SimulationRunRepository runRepository;
    private final CallbackExecutionRepository executionRepository;
    private final SimulationScheduler scheduler;

    public RunService(
            SimulationRunRepository runRepository,
            CallbackExecutionRepository executionRepository,
            SimulationScheduler scheduler
    ) {
        this.runRepository = runRepository;
        this.executionRepository = executionRepository;
        this.scheduler = scheduler;
    }

    @Transactional(readOnly = true)
    public List<RunSummary> list(RunStatus status) {
        List<SimulationRun> runs = status == null
                ? runRepository.findAllByOrderByStartedAtDesc()
                : runRepository.findByStatusOrderByStartedAtDesc(status);
        return runs.stream().map(this::toSummary).toList();
    }

    @Transactional(readOnly = true)
    public RunDetail get(UUID id) {
        SimulationRun run = runRepository.findWithTemplateById(id).orElseThrow();
        List<ExecutionDetail> executions = executionRepository.findByRun_IdOrderByScheduledAtAsc(id).stream()
                .map(execution -> new ExecutionDetail(
                        execution.getId(),
                        execution.getStep().getId(),
                        execution.getStep().getStepOrder(),
                        execution.getScheduledAt(),
                        execution.getFiredAt(),
                        execution.getStatus(),
                        execution.getResponseCode(),
                        execution.getFiredPayload()
                ))
                .toList();
        return new RunDetail(
                run.getId(),
                run.getTemplate().getName(),
                run.getStatus(),
                run.getStartedAt(),
                run.getCompletedAt(),
                run.getExtractedVariables(),
                run.getRawRequestPayload(),
                executions
        );
    }

    @Transactional
    public void cancel(UUID id) {
        SimulationRun run = runRepository.findById(id).orElseThrow();
        scheduler.cancel(id);
        run.setStatus(RunStatus.CANCELLED);
        run.setCompletedAt(LocalDateTime.now());
        runRepository.save(run);
        log.info("Simulation run cancelled runId={}", id);
    }

    private RunSummary toSummary(SimulationRun run) {
        return new RunSummary(
                run.getId(),
                run.getTemplate().getName(),
                run.getStatus(),
                run.getStartedAt(),
                run.getCompletedAt()
        );
    }
}
