package com.asyncsim.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "simulation_run")
public class SimulationRun {
    @Id
    private UUID id = UUID.randomUUID();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id", nullable = false)
    private SimulationTemplate template;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RunStatus status = RunStatus.RUNNING;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt = LocalDateTime.now();

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "extracted_variables", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> extractedVariables = new HashMap<>();

    @Column(name = "raw_request_payload", nullable = false)
    private String rawRequestPayload;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public SimulationTemplate getTemplate() { return template; }
    public void setTemplate(SimulationTemplate template) { this.template = template; }
    public RunStatus getStatus() { return status; }
    public void setStatus(RunStatus status) { this.status = status; }
    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    public Map<String, Object> getExtractedVariables() { return extractedVariables; }
    public void setExtractedVariables(Map<String, Object> extractedVariables) { this.extractedVariables = extractedVariables; }
    public String getRawRequestPayload() { return rawRequestPayload; }
    public void setRawRequestPayload(String rawRequestPayload) { this.rawRequestPayload = rawRequestPayload; }
}
