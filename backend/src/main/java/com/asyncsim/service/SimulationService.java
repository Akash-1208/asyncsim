package com.asyncsim.service;

import com.asyncsim.dto.RunDtos.TriggerResult;
import com.asyncsim.entity.CallbackExecution;
import com.asyncsim.entity.CallbackStep;
import com.asyncsim.entity.RunStatus;
import com.asyncsim.entity.SimulationRun;
import com.asyncsim.entity.SimulationTemplate;
import com.asyncsim.entity.TriggerHttpMethod;
import com.asyncsim.repository.CallbackExecutionRepository;
import com.asyncsim.repository.SimulationRunRepository;
import com.asyncsim.repository.TemplateRepository;
import com.asyncsim.scheduler.SimulationScheduler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.springframework.http.HttpStatus.METHOD_NOT_ALLOWED;

@Service
public class SimulationService {
    private static final Logger log = LoggerFactory.getLogger(SimulationService.class);

    private final TemplateRepository templateRepository;
    private final SimulationRunRepository runRepository;
    private final CallbackExecutionRepository executionRepository;
    private final VariableExtractor variableExtractor;
    private final PayloadRenderer payloadRenderer;
    private final SimulationScheduler scheduler;
    private final CallbackExecutor callbackExecutor;
    private final AssertionEvaluator assertionEvaluator;   // F4
    private final DependencyResolver dependencyResolver;   // F3

    public SimulationService(
            TemplateRepository templateRepository,
            SimulationRunRepository runRepository,
            CallbackExecutionRepository executionRepository,
            VariableExtractor variableExtractor,
            PayloadRenderer payloadRenderer,
            SimulationScheduler scheduler,
            CallbackExecutor callbackExecutor,
            AssertionEvaluator assertionEvaluator,
            DependencyResolver dependencyResolver
    ) {
        this.templateRepository   = templateRepository;
        this.runRepository        = runRepository;
        this.executionRepository  = executionRepository;
        this.variableExtractor    = variableExtractor;
        this.payloadRenderer      = payloadRenderer;
        this.scheduler            = scheduler;
        this.callbackExecutor     = callbackExecutor;
        this.assertionEvaluator   = assertionEvaluator;
        this.dependencyResolver   = dependencyResolver;
    }

    @Transactional
    public TriggerResult trigger(String templateName, String rawPayload, TriggerHttpMethod requestMethod) {
        log.info("Simulation trigger received for template={} method={}", templateName, requestMethod);
        SimulationTemplate template = templateRepository.findWithStepsByName(templateName).orElseThrow();
        return trigger(template, rawPayload, requestMethod);
    }

    @Transactional
    public TriggerResult trigger(SimulationTemplate template, String rawPayload, TriggerHttpMethod requestMethod) {
        String templateName = template.getName();

        // -- Method guard -----------------------------------------------------
        if (template.getTriggerHttpMethod() != requestMethod) {
            log.info(
                    "Simulation trigger rejected template={} expectedMethod={} actualMethod={}",
                    templateName, template.getTriggerHttpMethod(), requestMethod
            );
            throw new ResponseStatusException(
                    METHOD_NOT_ALLOWED,
                    "Template " + templateName + " expects " + template.getTriggerHttpMethod()
            );
        }

        // -- F4: Request Assertion Evaluation ---------------------------------
        // Evaluated before variable extraction so assertions can guard against
        // malformed requests that would cause extraction to fail.
        if (template.getAssertions() != null && !template.getAssertions().isEmpty()) {
            List<String> failures = assertionEvaluator.evaluate(template.getAssertions(), rawPayload);
            if (!failures.isEmpty()) {
                log.info(
                        "Assertion failures for template={} count={} failures={}",
                        templateName, failures.size(), failures
                );
                throw new AssertionFailureException(
                        template.getAssertionFailureStatus(),
                        template.getAssertionFailureBody(),
                        failures
                );
            }
        }

        // -- Variable Extraction -----------------------------------------------
        // When autoMapBody is enabled every top-level body field is first flattened
        // into the variable map (type ANY), then explicit mappings are applied on
        // top, potentially with type validation.
        Map<String, Object> variables = variableExtractor.extract(
                rawPayload, template.getVariableMappings(), template.isAutoMapBody());
        log.info("Extracted variables for template={} autoMapBody={}: {}",
                templateName, template.isAutoMapBody(), variables);

        // -- F3: Dependency Resolution -----------------------------------------
        // Merge variables from a prior run so cancel/override templates can reference
        // IDs and correlation keys generated by the original create/start template.
        // Prior run variables are the base; current request variables override them.
        dependencyResolver.resolve(template, rawPayload).ifPresent(priorRun -> {
            log.info(
                    "Merging prior run variables template={} priorRunId={} priorVars={}",
                    templateName, priorRun.getId(), priorRun.getExtractedVariables()
            );
            // Build merged map: prior run as base, current request values on top
            Map<String, Object> merged = new LinkedHashMap<>(priorRun.getExtractedVariables());
            merged.putAll(variables);
            variables.clear();
            variables.putAll(merged);

            // Stop the prior run's pending callbacks so SUCCEEDED never fires
            // after a CANCELLED override template fires CANCELLED.
            boolean wasCancelled = scheduler.cancel(priorRun.getId());
            if (wasCancelled) {
                priorRun.setStatus(RunStatus.CANCELLED);
                priorRun.setCompletedAt(LocalDateTime.now());
                runRepository.save(priorRun);
                log.info("Prior run cancelled priorRunId={} template={}", priorRun.getId(), templateName);
            }
        });

        // -- Create Run --------------------------------------------------------
        SimulationRun run = new SimulationRun();
        run.setTemplate(template);
        run.setExtractedVariables(variables);
        run.setRawRequestPayload(rawPayload);
        run = runRepository.save(run);
        log.info(
                "Simulation run created runId={} template={} steps={}",
                run.getId(), templateName, template.getSteps().size()
        );

        // -- F1: Render Immediate Response & Write Back Generated Values -------
        // Rendering the immediate response body may produce $function values
        // (e.g. {{$randomUUID}}). These are written back to the run's
        // extractedVariables so all subsequent callback steps can use the same
        // stable values via plain {{varName}} tokens.
        PayloadRenderer.RenderResult immediateRender =
                payloadRenderer.render(template.getImmediateResponseBody(), variables);

        if (!immediateRender.generatedValues().isEmpty()) {
            log.info(
                    "Generated values from immediate response render runId={} generated={}",
                    run.getId(), immediateRender.generatedValues()
            );
            variables.putAll(immediateRender.generatedValues());
            run.setExtractedVariables(variables);
            run = runRepository.save(run);
        }

        // -- Schedule Callback Steps -------------------------------------------
        LocalDateTime now = LocalDateTime.now();
        int accumulatedDelaySeconds = 0;
        for (CallbackStep step : template.getSteps()) {
            accumulatedDelaySeconds += step.getDelaySeconds();
            CallbackExecution execution = new CallbackExecution();
            execution.setRun(run);
            execution.setStep(step);
            execution.setScheduledAt(now.plusSeconds(accumulatedDelaySeconds));
            execution = executionRepository.save(execution);
            var executionId = execution.getId();
            scheduler.schedule(run.getId(), () -> callbackExecutor.fire(executionId), accumulatedDelaySeconds);
            log.info(
                    "Callback scheduled runId={} executionId={} stepOrder={} waitSeconds={} scheduledAfterSeconds={}",
                    run.getId(), executionId, step.getStepOrder(),
                    step.getDelaySeconds(), accumulatedDelaySeconds
            );
        }

        log.info(
                "Immediate response ready runId={} status={}",
                run.getId(), template.getImmediateResponseStatus()
        );
        return new TriggerResult(
                run.getId(),
                template.getSteps().size(),
                template.getImmediateResponseStatus(),
                immediateRender.rendered()
        );
    }
}
