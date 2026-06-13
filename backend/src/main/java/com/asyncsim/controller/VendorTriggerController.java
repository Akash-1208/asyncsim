package com.asyncsim.controller;

import com.asyncsim.dto.RunDtos.TriggerResult;
import com.asyncsim.entity.TriggerHttpMethod;
import com.asyncsim.service.AssertionFailureException;
import com.asyncsim.service.SimulationService;
import com.asyncsim.service.TriggerContextBuilder;
import com.asyncsim.service.VendorTriggerService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@RestController
@Order
public class VendorTriggerController {
    private final VendorTriggerService vendorTriggerService;
    private final SimulationService simulationService;
    private final TriggerContextBuilder triggerContextBuilder;

    public VendorTriggerController(
            VendorTriggerService vendorTriggerService,
            SimulationService simulationService,
            TriggerContextBuilder triggerContextBuilder
    ) {
        this.vendorTriggerService = vendorTriggerService;
        this.simulationService = simulationService;
        this.triggerContextBuilder = triggerContextBuilder;
    }

    @RequestMapping(
            value = "/**",
            method = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT, RequestMethod.PATCH, RequestMethod.DELETE}
    )
    public ResponseEntity<String> trigger(@RequestBody(required = false) String payload, HttpServletRequest request) {
        String path = request.getRequestURI();
        if (path.startsWith("/api/templates") || path.startsWith("/api/runs") || path.startsWith("/api/simulate")) {
            throw new ResponseStatusException(NOT_FOUND);
        }

        TriggerHttpMethod method = TriggerHttpMethod.valueOf(request.getMethod());

        // Pass the raw body to find() so F2 RPC discriminator can inspect it.
        var match = vendorTriggerService.find(method, path, payload)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "No AsyncSim template matches " + method + " " + path));

        String triggerPayload = triggerContextBuilder.build(
                match.template().getName(),
                payload,
                request,
                match.pathVariables()
        );

        try {
            TriggerResult result = simulationService.trigger(match.template(), triggerPayload, method);
            return ResponseEntity
                    .status(HttpStatusCode.valueOf(result.immediateStatus()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-AsyncSim-Run-Id", result.runId().toString())
                    .header("X-AsyncSim-Steps-Scheduled", String.valueOf(result.stepsScheduled()))
                    .body(result.immediateBody());
        } catch (AssertionFailureException ex) {
            // F4: return the template's configured failure status and body directly,
            // bypassing the generic ApiExceptionHandler so the exact body is preserved.
            String body = ex.getBody() != null ? ex.getBody() : buildAssertionErrorJson(ex.getFailures());
            return ResponseEntity
                    .status(HttpStatusCode.valueOf(ex.getStatus()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body);
        }
    }

    private String buildAssertionErrorJson(java.util.List<String> failures) {
        StringBuilder sb = new StringBuilder("{\"error\":\"Request validation failed\",\"failures\":[");
        for (int i = 0; i < failures.size(); i++) {
            sb.append("\"").append(failures.get(i).replace("\"", "\\\"")).append("\"");
            if (i < failures.size() - 1) sb.append(",");
        }
        sb.append("]}");
        return sb.toString();
    }
}
