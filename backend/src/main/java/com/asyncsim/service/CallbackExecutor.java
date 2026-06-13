package com.asyncsim.service;

import com.asyncsim.entity.CallbackExecution;
import com.asyncsim.entity.DeliveryMode;
import com.asyncsim.entity.ExecutionStatus;
import com.asyncsim.entity.FailureMode;
import com.asyncsim.entity.RunStatus;
import com.asyncsim.entity.SimulationRun;
import com.asyncsim.repository.CallbackExecutionRepository;
import com.asyncsim.repository.SimulationRunRepository;
import com.asyncsim.scheduler.SimulationScheduler;
import com.asyncsim.wamp.WampBroker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Service
public class CallbackExecutor {
    private static final Logger log = LoggerFactory.getLogger(CallbackExecutor.class);

    private final CallbackExecutionRepository executionRepository;
    private final SimulationRunRepository runRepository;
    private final PayloadRenderer payloadRenderer;
    private final WebClient webClient;
    private final SimpMessagingTemplate messagingTemplate;
    private final SimulationScheduler scheduler;
    private final WampBroker wampBroker;

    public CallbackExecutor(
            CallbackExecutionRepository executionRepository,
            SimulationRunRepository runRepository,
            PayloadRenderer payloadRenderer,
            WebClient webClient,
            SimpMessagingTemplate messagingTemplate,
            SimulationScheduler scheduler,
            WampBroker wampBroker
    ) {
        this.executionRepository = executionRepository;
        this.runRepository = runRepository;
        this.payloadRenderer = payloadRenderer;
        this.webClient = webClient;
        this.messagingTemplate = messagingTemplate;
        this.scheduler = scheduler;
        this.wampBroker = wampBroker;
    }

    @Transactional
    public void fire(UUID executionId) {
        log.info("Callback fire started executionId={}", executionId);
        CallbackExecution execution = executionRepository.findById(executionId).orElseThrow();
        SimulationRun run = execution.getRun();
        if (run.getStatus() != RunStatus.RUNNING) {
            log.info("Callback skipped executionId={} runId={} status={}", executionId, run.getId(), run.getStatus());
            return;
        }

        FailureMode mode = execution.getStep().getFailureMode();
        if (mode == FailureMode.DROP) {
            mark(execution, ExecutionStatus.DROPPED, null, null);
            log.info("Callback dropped runId={} executionId={} stepOrder={}", run.getId(), executionId, execution.getStep().getStepOrder());
            completeRunIfDone(run.getId());
            return;
        }

        if (mode == FailureMode.DELAY) {
            maybeDelay(execution.getStep().getFailureConfig());
        }
        String payload = payloadRenderer.renderString(execution.getStep().getPayloadTemplate(), run.getExtractedVariables());
        if (mode == FailureMode.INVALID_PAYLOAD) {
            payload = "{ invalid-json: true";
        }

        DeliveryResult result = deliver(run, payload);
        mark(execution, result.success() ? ExecutionStatus.SUCCESS : ExecutionStatus.FAILED, result.responseCode(), payload);
        log.info(
                "Callback fired runId={} executionId={} stepOrder={} mode={} success={} responseCode={}",
                run.getId(),
                executionId,
                execution.getStep().getStepOrder(),
                run.getTemplate().getDeliveryMode(),
                result.success(),
                result.responseCode()
        );

        if (mode == FailureMode.DUPLICATE) {
            DeliveryResult duplicate = deliver(run, payload);
            CallbackExecution duplicateExecution = new CallbackExecution();
            duplicateExecution.setRun(run);
            duplicateExecution.setStep(execution.getStep());
            duplicateExecution.setScheduledAt(execution.getScheduledAt());
            duplicateExecution.setFiredAt(LocalDateTime.now());
            duplicateExecution.setStatus(duplicate.success() ? ExecutionStatus.DUPLICATE : ExecutionStatus.FAILED);
            duplicateExecution.setResponseCode(duplicate.responseCode());
            duplicateExecution.setFiredPayload(payload);
            executionRepository.save(duplicateExecution);
            log.info(
                    "Duplicate callback fired runId={} originalExecutionId={} stepOrder={} success={} responseCode={}",
                    run.getId(),
                    executionId,
                    execution.getStep().getStepOrder(),
                    duplicate.success(),
                    duplicate.responseCode()
            );
        }

        completeRunIfDone(run.getId());
    }

    private DeliveryResult deliver(SimulationRun run, String payload) {
        if (run.getTemplate().getDeliveryMode() == DeliveryMode.WEBSOCKET) {
            log.info("Sending WebSocket callback runId={} topic={}", run.getId(), run.getTemplate().getWsTopic());
            messagingTemplate.convertAndSend(run.getTemplate().getWsTopic(), payload);
            messagingTemplate.convertAndSend("/topic/runs", Map.of("runId", run.getId(), "event", "CALLBACK_FIRED"));
            return new DeliveryResult(true, null);
        }
        if (run.getTemplate().getDeliveryMode() == DeliveryMode.WAMP) {
            log.info(
                    "Sending WAMP callback runId={} realm={} topic={}",
                    run.getId(),
                    run.getTemplate().getWampRealm(),
                    run.getTemplate().getWampTopic()
            );
            boolean success = wampBroker.publish(run.getTemplate().getWampRealm(), run.getTemplate().getWampTopic(), payload);
            messagingTemplate.convertAndSend("/topic/runs", Map.of("runId", run.getId(), "event", "CALLBACK_FIRED"));
            return new DeliveryResult(success, null);
        }

        try {
            log.info("Sending HTTP callback runId={} targetUrl={}", run.getId(), run.getTemplate().getTargetUrl());
            int status = webClient.post()
                    .uri(run.getTemplate().getTargetUrl())
                    .header("Content-Type", "application/json")
                    .bodyValue(payload)
                    .exchangeToMono(response -> response.releaseBody().thenReturn(response.statusCode().value()))
                    .block();
            messagingTemplate.convertAndSend("/topic/runs", Map.of("runId", run.getId(), "event", "CALLBACK_FIRED"));
            return new DeliveryResult(status >= 200 && status < 300, status);
        } catch (RuntimeException ex) {
            log.warn("HTTP callback failed runId={} targetUrl={} error={}", run.getId(), run.getTemplate().getTargetUrl(), ex.getMessage());
            return new DeliveryResult(false, null);
        }
    }

    private void mark(CallbackExecution execution, ExecutionStatus status, Integer responseCode, String payload) {
        execution.setFiredAt(LocalDateTime.now());
        execution.setStatus(status);
        execution.setResponseCode(responseCode);
        execution.setFiredPayload(payload);
        executionRepository.save(execution);
    }

    private void maybeDelay(Map<String, Object> config) {
        Object value = config == null ? null : config.get("extraDelaySeconds");
        if (!(value instanceof Number seconds) || seconds.intValue() <= 0) {
            return;
        }
        try {
            Thread.sleep(seconds.longValue() * 1000L);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    private void completeRunIfDone(UUID runId) {
        SimulationRun run = runRepository.findById(runId).orElseThrow();
        long total = executionRepository.countByRun_Id(runId);
        long finished = executionRepository.countByRun_IdAndStatusNot(runId, ExecutionStatus.SCHEDULED);
        if (total > 0 && total == finished) {
            run.setStatus(RunStatus.COMPLETED);
            run.setCompletedAt(LocalDateTime.now());
            runRepository.save(run);
            scheduler.clear(runId);
            messagingTemplate.convertAndSend("/topic/runs", Map.of("runId", runId, "event", "RUN_COMPLETED"));
            log.info("Simulation run completed runId={}", runId);
        }
    }

    private record DeliveryResult(boolean success, Integer responseCode) {
    }
}
