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

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "callback_step")
public class CallbackStep {
    @Id
    private UUID id = UUID.randomUUID();

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id", nullable = false)
    private SimulationTemplate template;

    @Column(name = "step_order", nullable = false)
    private int stepOrder;

    @Column(name = "delay_seconds", nullable = false)
    private int delaySeconds;

    @Column(name = "payload_template", nullable = false)
    private String payloadTemplate;

    @Enumerated(EnumType.STRING)
    @Column(name = "failure_mode", nullable = false)
    private FailureMode failureMode = FailureMode.NONE;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "failure_config", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> failureConfig = new HashMap<>();

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public SimulationTemplate getTemplate() { return template; }
    public void setTemplate(SimulationTemplate template) { this.template = template; }
    public int getStepOrder() { return stepOrder; }
    public void setStepOrder(int stepOrder) { this.stepOrder = stepOrder; }
    public int getDelaySeconds() { return delaySeconds; }
    public void setDelaySeconds(int delaySeconds) { this.delaySeconds = delaySeconds; }
    public String getPayloadTemplate() { return payloadTemplate; }
    public void setPayloadTemplate(String payloadTemplate) { this.payloadTemplate = payloadTemplate; }
    public FailureMode getFailureMode() { return failureMode; }
    public void setFailureMode(FailureMode failureMode) { this.failureMode = failureMode; }
    public Map<String, Object> getFailureConfig() { return failureConfig; }
    public void setFailureConfig(Map<String, Object> failureConfig) { this.failureConfig = failureConfig; }
}
