package com.asyncsim.controller;

import com.asyncsim.dto.RunDtos.TriggerResult;
import com.asyncsim.entity.TriggerHttpMethod;
import com.asyncsim.service.SimulationService;
import com.asyncsim.service.TriggerContextBuilder;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/simulate")
public class SimulateController {
    private final SimulationService simulationService;
    private final TriggerContextBuilder triggerContextBuilder;

    public SimulateController(SimulationService simulationService, TriggerContextBuilder triggerContextBuilder) {
        this.simulationService = simulationService;
        this.triggerContextBuilder = triggerContextBuilder;
    }

    @RequestMapping(
            value = {"/{templateName}", "/{templateName}/**"},
            method = {RequestMethod.GET, RequestMethod.POST, RequestMethod.PUT, RequestMethod.PATCH, RequestMethod.DELETE}
    )
    public ResponseEntity<String> trigger(
            @PathVariable String templateName,
            @RequestBody(required = false) String payload,
            HttpServletRequest request
    ) {
        TriggerHttpMethod method = TriggerHttpMethod.valueOf(request.getMethod());
        String triggerPayload = triggerContextBuilder.build(templateName, payload, request, Map.of());
        TriggerResult result = simulationService.trigger(templateName, triggerPayload, method);
        return ResponseEntity
                .status(HttpStatusCode.valueOf(result.immediateStatus()))
                .header("X-AsyncSim-Run-Id", result.runId().toString())
                .header("X-AsyncSim-Steps-Scheduled", String.valueOf(result.stepsScheduled()))
                .body(result.immediateBody());
    }
}
