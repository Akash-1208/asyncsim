package com.asyncsim.service;

import com.asyncsim.dto.TemplateDtos.CallbackStepRequest;
import com.asyncsim.dto.TemplateDtos.CallbackStepResponse;
import com.asyncsim.dto.TemplateDtos.TemplateRequest;
import com.asyncsim.dto.TemplateDtos.TemplateResponse;
import com.asyncsim.entity.AssertionRule;
import com.asyncsim.entity.CallbackStep;
import com.asyncsim.entity.FailureMode;
import com.asyncsim.entity.SimulationTemplate;
import com.asyncsim.entity.TriggerHttpMethod;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;

@Component
public class TemplateMapper {
    public SimulationTemplate toEntity(TemplateRequest request) {
        SimulationTemplate template = new SimulationTemplate();
        apply(template, request);
        return template;
    }

    public void apply(SimulationTemplate template, TemplateRequest request) {
        template.setName(request.name());
        template.setDescription(request.description());
        template.setDeliveryMode(request.deliveryMode());
        template.setTargetUrl(request.targetUrl());
        template.setWsTopic(request.wsTopic());
        template.setTriggerPath(request.triggerPath());
        template.setWampEndpoint(request.wampEndpoint());
        template.setWampRealm(request.wampRealm());
        template.setWampTopic(request.wampTopic());
        template.setTriggerHttpMethod(
                request.triggerHttpMethod() != null
                        ? request.triggerHttpMethod()
                        : TriggerHttpMethod.POST
        );
        template.setVariableMappings(request.variableMappings() == null ? new ArrayList<>() : request.variableMappings());
        template.setAutoMapBody(request.autoMapBody());
        template.setImmediateResponseStatus(request.immediateResponseStatus());
        template.setImmediateResponseBody(request.immediateResponseBody());

        // F2 - RPC Discriminator
        template.setRpcDiscriminatorPath(request.rpcDiscriminatorPath());
        template.setRpcDiscriminatorValue(request.rpcDiscriminatorValue());

        // F3 - Linked Template
        template.setDependsOnTemplate(request.dependsOnTemplate());
        template.setDependsOnMatchPath(request.dependsOnMatchPath());
        template.setDependsOnMatchVar(request.dependsOnMatchVar());

        // F4 - Request Assertions
        template.setAssertions(request.assertions() == null ? new ArrayList<>() : request.assertions());
        template.setAssertionFailureStatus(request.assertionFailureStatus() > 0 ? request.assertionFailureStatus() : 400);
        template.setAssertionFailureBody(request.assertionFailureBody());

        template.getSteps().clear();
        List<CallbackStepRequest> steps = request.steps() == null ? List.of() : request.steps();
        for (CallbackStepRequest stepRequest : steps) {
            CallbackStep step = new CallbackStep();
            step.setTemplate(template);
            step.setStepOrder(stepRequest.stepOrder());
            step.setDelaySeconds(stepRequest.delaySeconds());
            step.setPayloadTemplate(stepRequest.payloadTemplate());
            step.setFailureMode(stepRequest.failureMode() == null ? FailureMode.NONE : stepRequest.failureMode());
            step.setFailureConfig(stepRequest.failureConfig() == null ? new HashMap<>() : stepRequest.failureConfig());
            template.getSteps().add(step);
        }
        template.getSteps().sort(Comparator.comparingInt(CallbackStep::getStepOrder));
    }

    public TemplateResponse toResponse(SimulationTemplate template) {
        return new TemplateResponse(
                template.getId(),
                template.getName(),
                template.getDescription(),
                template.getDeliveryMode(),
                template.getTargetUrl(),
                template.getWsTopic(),
                template.getTriggerPath(),
                template.getWampEndpoint(),
                template.getWampRealm(),
                template.getWampTopic(),
                template.getTriggerHttpMethod(),
                template.getVariableMappings(),
                template.isAutoMapBody(),
                template.getImmediateResponseStatus(),
                template.getImmediateResponseBody(),
                template.getCreatedAt(),
                template.getSteps().stream().map(this::toResponse).toList(),
                // F2
                template.getRpcDiscriminatorPath(),
                template.getRpcDiscriminatorValue(),
                // F3
                template.getDependsOnTemplate(),
                template.getDependsOnMatchPath(),
                template.getDependsOnMatchVar(),
                // F4
                template.getAssertions() == null ? List.of() : template.getAssertions(),
                template.getAssertionFailureStatus(),
                template.getAssertionFailureBody()
        );
    }

    private CallbackStepResponse toResponse(CallbackStep step) {
        return new CallbackStepResponse(
                step.getId(),
                step.getStepOrder(),
                step.getDelaySeconds(),
                step.getPayloadTemplate(),
                step.getFailureMode(),
                step.getFailureConfig()
        );
    }
}
