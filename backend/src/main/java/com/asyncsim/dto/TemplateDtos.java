package com.asyncsim.dto;

import com.asyncsim.entity.AssertionRule;
import com.asyncsim.entity.DeliveryMode;
import com.asyncsim.entity.FailureMode;
import com.asyncsim.entity.TriggerHttpMethod;
import com.asyncsim.entity.VariableMapping;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class TemplateDtos {
    private TemplateDtos() {
    }

    public record TemplateRequest(
            String name,
            String description,
            DeliveryMode deliveryMode,
            String targetUrl,
            String wsTopic,
            String triggerPath,
            String wampEndpoint,
            String wampRealm,
            String wampTopic,
            TriggerHttpMethod triggerHttpMethod,
            List<VariableMapping> variableMappings,
            boolean autoMapBody,
            int immediateResponseStatus,
            String immediateResponseBody,
            List<CallbackStepRequest> steps,

            // F2 - RPC Discriminator
            String rpcDiscriminatorPath,
            String rpcDiscriminatorValue,

            // F3 - Linked Template
            String dependsOnTemplate,
            String dependsOnMatchPath,
            String dependsOnMatchVar,

            // F4 - Request Assertions
            List<AssertionRule> assertions,
            int assertionFailureStatus,
            String assertionFailureBody
    ) {
    }

    public record CallbackStepRequest(
            int stepOrder,
            int delaySeconds,
            String payloadTemplate,
            FailureMode failureMode,
            Map<String, Object> failureConfig
    ) {
    }

    public record TemplateResponse(
            UUID id,
            String name,
            String description,
            DeliveryMode deliveryMode,
            String targetUrl,
            String wsTopic,
            String triggerPath,
            String wampEndpoint,
            String wampRealm,
            String wampTopic,
            TriggerHttpMethod triggerHttpMethod,
            List<VariableMapping> variableMappings,
            boolean autoMapBody,
            int immediateResponseStatus,
            String immediateResponseBody,
            LocalDateTime createdAt,
            List<CallbackStepResponse> steps,

            // F2 - RPC Discriminator
            String rpcDiscriminatorPath,
            String rpcDiscriminatorValue,

            // F3 - Linked Template
            String dependsOnTemplate,
            String dependsOnMatchPath,
            String dependsOnMatchVar,

            // F4 - Request Assertions
            List<AssertionRule> assertions,
            int assertionFailureStatus,
            String assertionFailureBody
    ) {
    }

    public record CallbackStepResponse(
            UUID id,
            int stepOrder,
            int delaySeconds,
            String payloadTemplate,
            FailureMode failureMode,
            Map<String, Object> failureConfig
    ) {
    }
}
