package com.asyncsim.service;

import com.asyncsim.dto.TemplateDtos.TemplateRequest;
import com.asyncsim.dto.TemplateDtos.TemplateResponse;
import com.asyncsim.entity.DeliveryMode;
import com.asyncsim.entity.SimulationTemplate;
import com.asyncsim.repository.CallbackExecutionRepository;
import com.asyncsim.repository.SimulationRunRepository;
import com.asyncsim.repository.TemplateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class TemplateService {
    private static final Set<Integer> ALLOWED_IMMEDIATE_RESPONSE_STATUSES = Set.of(
            200,
            201,
            202,
            204,
            400,
            401,
            403,
            404,
            409,
            422,
            429,
            500,
            502,
            503
    );

    private final TemplateRepository templateRepository;
    private final CallbackExecutionRepository executionRepository;
    private final SimulationRunRepository runRepository;
    private final TemplateMapper mapper;

    public TemplateService(
            TemplateRepository templateRepository,
            CallbackExecutionRepository executionRepository,
            SimulationRunRepository runRepository,
            TemplateMapper mapper
    ) {
        this.templateRepository = templateRepository;
        this.executionRepository = executionRepository;
        this.runRepository = runRepository;
        this.mapper = mapper;
    }

    @Transactional
    public TemplateResponse create(TemplateRequest request) {
        validate(request);
        SimulationTemplate template = mapper.toEntity(request);
        return mapper.toResponse(templateRepository.save(template));
    }

    @Transactional(readOnly = true)
    public List<TemplateResponse> list() {
        return templateRepository.findAll().stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public TemplateResponse get(UUID id) {
        return templateRepository.findWithStepsById(id).map(mapper::toResponse).orElseThrow();
    }

    @Transactional
    public TemplateResponse update(UUID id, TemplateRequest request) {
        validate(request);
        SimulationTemplate template = templateRepository.findWithStepsById(id).orElseThrow();
        template.getSteps().clear();
        templateRepository.flush();
        mapper.apply(template, request);
        return mapper.toResponse(templateRepository.save(template));
    }

    @Transactional
    public void delete(UUID id) {
        executionRepository.deleteByTemplateId(id);
        runRepository.deleteByTemplateId(id);
        templateRepository.deleteById(id);
    }

    private void validate(TemplateRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new IllegalArgumentException("Template name is required");
        }
        if (request.deliveryMode() == null) {
            throw new IllegalArgumentException("Delivery mode is required");
        }
        if (request.triggerPath() == null || request.triggerPath().isBlank() || !request.triggerPath().startsWith("/")) {
            throw new IllegalArgumentException("Trigger path is required and must start with /");
        }
        if (request.deliveryMode() == DeliveryMode.HTTP && (request.targetUrl() == null || request.targetUrl().isBlank())) {
            throw new IllegalArgumentException("HTTP templates require targetUrl");
        }
        if (request.deliveryMode() == DeliveryMode.WEBSOCKET && (request.wsTopic() == null || request.wsTopic().isBlank())) {
            throw new IllegalArgumentException("WebSocket templates require wsTopic");
        }
        if (request.deliveryMode() == DeliveryMode.WAMP) {
            if (request.wampEndpoint() == null || request.wampEndpoint().isBlank()) {
                throw new IllegalArgumentException("WAMP templates require wampEndpoint");
            }
            if (request.wampRealm() == null || request.wampRealm().isBlank()) {
                throw new IllegalArgumentException("WAMP templates require wampRealm");
            }
            if (request.wampTopic() == null || request.wampTopic().isBlank()) {
                throw new IllegalArgumentException("WAMP templates require wampTopic");
            }
        }
        if (!ALLOWED_IMMEDIATE_RESPONSE_STATUSES.contains(request.immediateResponseStatus())) {
            throw new IllegalArgumentException("Immediate response status is not supported");
        }
        // F2 - RPC discriminator: both path and value must be set together, or neither
        boolean hasDiscPath  = request.rpcDiscriminatorPath()  != null && !request.rpcDiscriminatorPath().isBlank();
        boolean hasDiscValue = request.rpcDiscriminatorValue() != null && !request.rpcDiscriminatorValue().isBlank();
        if (hasDiscPath != hasDiscValue) {
            throw new IllegalArgumentException(
                    "rpcDiscriminatorPath and rpcDiscriminatorValue must both be set or both be empty"
            );
        }
        // F3 - Linked template: matchPath and matchVar must both be set if either is provided
        boolean hasMatchPath = request.dependsOnMatchPath() != null && !request.dependsOnMatchPath().isBlank();
        boolean hasMatchVar  = request.dependsOnMatchVar()  != null && !request.dependsOnMatchVar().isBlank();
        if (hasMatchPath != hasMatchVar) {
            throw new IllegalArgumentException(
                    "dependsOnMatchPath and dependsOnMatchVar must both be set or both be empty"
            );
        }
        // F4 - Assertion failure status must be a valid HTTP status if assertions are present
        if (request.assertions() != null && !request.assertions().isEmpty()) {
            if (!ALLOWED_IMMEDIATE_RESPONSE_STATUSES.contains(request.assertionFailureStatus())) {
                throw new IllegalArgumentException(
                        "assertionFailureStatus " + request.assertionFailureStatus() + " is not a supported HTTP status code"
                );
            }
        }
    }
}
