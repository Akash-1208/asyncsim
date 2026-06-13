package com.asyncsim.controller;

import com.asyncsim.dto.RunDtos.RunDetail;
import com.asyncsim.dto.RunDtos.RunSummary;
import com.asyncsim.entity.RunStatus;
import com.asyncsim.service.RunService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/runs")
public class RunController {
    private final RunService runService;

    public RunController(RunService runService) {
        this.runService = runService;
    }

    @GetMapping
    public List<RunSummary> list(@RequestParam(required = false) RunStatus status) {
        return runService.list(status);
    }

    @GetMapping("/{id}")
    public RunDetail get(@PathVariable UUID id) {
        return runService.get(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable UUID id) {
        runService.cancel(id);
    }
}
