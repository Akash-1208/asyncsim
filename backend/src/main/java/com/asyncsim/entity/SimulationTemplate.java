package com.asyncsim.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "simulation_template")
public class SimulationTemplate {
    @Id
    private UUID id = UUID.randomUUID();

    @Column(nullable = false, unique = true)
    private String name;

    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_mode", nullable = false)
    private DeliveryMode deliveryMode;

    @Column(name = "target_url")
    private String targetUrl;

    @Column(name = "ws_topic")
    private String wsTopic;

    @Column(name = "trigger_path")
    private String triggerPath;

    @Column(name = "wamp_endpoint")
    private String wampEndpoint;

    @Column(name = "wamp_realm")
    private String wampRealm;

    @Column(name = "wamp_topic")
    private String wampTopic;

    @Enumerated(EnumType.STRING)
    @Column(name = "trigger_http_method", nullable = false)
    private TriggerHttpMethod triggerHttpMethod = TriggerHttpMethod.POST;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "variable_mappings", columnDefinition = "jsonb", nullable = false)
    private List<VariableMapping> variableMappings = new ArrayList<>();

    @Column(name = "imm_response_status", nullable = false)
    private int immediateResponseStatus = 202;

    @Column(name = "imm_response_body")
    private String immediateResponseBody;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "template", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("stepOrder asc")
    private List<CallbackStep> steps = new ArrayList<>();

    // -- F2: RPC Discriminator -------------------------------------------------
    /** JSONPath into the request body to extract the discriminator value. E.g. {@code $.method} */
    @Column(name = "rpc_discriminator_path")
    private String rpcDiscriminatorPath;

    /** The value that the discriminator path must resolve to for this template to match. E.g. {@code createMission} */
    @Column(name = "rpc_discriminator_value")
    private String rpcDiscriminatorValue;

    // -- F3: Linked Template (Dependency Resolution) ---------------------------
    /** Name of the template whose prior run variables should be merged into this run. */
    @Column(name = "depends_on_template")
    private String dependsOnTemplate;

    /**
     * JSONPath into THIS request body to extract the lookup value.
     * E.g. {@code $.params.missionId}
     */
    @Column(name = "depends_on_match_path")
    private String dependsOnMatchPath;

    /**
     * The variable name in the PRIOR run's {@code extractedVariables} to match against.
     * E.g. {@code missionId}
     */
    @Column(name = "depends_on_match_var")
    private String dependsOnMatchVar;

    // -- F4: Request Assertions ------------------------------------------------
    /** List of validation rules checked before variable extraction. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "assertions", columnDefinition = "jsonb", nullable = false)
    private List<AssertionRule> assertions = new ArrayList<>();

    /** HTTP status returned when any assertion fails. */
    @Column(name = "assertion_failure_status", nullable = false)
    private int assertionFailureStatus = 400;

    /** Response body returned when any assertion fails. May contain {{variable}} tokens. */
    @Column(name = "assertion_failure_body")
    private String assertionFailureBody;

    // -- Hybrid Variable Mapping -----------------------------------------------
    /**
     * When {@code true} every top-level key in the parsed request body is
     * automatically added to the run's variable map (as type ANY) before
     * explicit {@link #variableMappings} are applied.  Explicit mappings
     * override auto-mapped values that share the same name.
     */
    @Column(name = "auto_map_body", nullable = false)
    private boolean autoMapBody = false;

    // -- Getters / Setters -----------------------------------------------------

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public DeliveryMode getDeliveryMode() { return deliveryMode; }
    public void setDeliveryMode(DeliveryMode deliveryMode) { this.deliveryMode = deliveryMode; }
    public String getTargetUrl() { return targetUrl; }
    public void setTargetUrl(String targetUrl) { this.targetUrl = targetUrl; }
    public String getWsTopic() { return wsTopic; }
    public void setWsTopic(String wsTopic) { this.wsTopic = wsTopic; }
    public String getTriggerPath() { return triggerPath; }
    public void setTriggerPath(String triggerPath) { this.triggerPath = triggerPath; }
    public String getWampEndpoint() { return wampEndpoint; }
    public void setWampEndpoint(String wampEndpoint) { this.wampEndpoint = wampEndpoint; }
    public String getWampRealm() { return wampRealm; }
    public void setWampRealm(String wampRealm) { this.wampRealm = wampRealm; }
    public String getWampTopic() { return wampTopic; }
    public void setWampTopic(String wampTopic) { this.wampTopic = wampTopic; }
    public TriggerHttpMethod getTriggerHttpMethod() { return triggerHttpMethod; }
    public void setTriggerHttpMethod(TriggerHttpMethod triggerHttpMethod) { this.triggerHttpMethod = triggerHttpMethod; }
    public List<VariableMapping> getVariableMappings() { return variableMappings; }
    public void setVariableMappings(List<VariableMapping> variableMappings) { this.variableMappings = variableMappings; }
    public int getImmediateResponseStatus() { return immediateResponseStatus; }
    public void setImmediateResponseStatus(int immediateResponseStatus) { this.immediateResponseStatus = immediateResponseStatus; }
    public String getImmediateResponseBody() { return immediateResponseBody; }
    public void setImmediateResponseBody(String immediateResponseBody) { this.immediateResponseBody = immediateResponseBody; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public List<CallbackStep> getSteps() { return steps; }
    public void setSteps(List<CallbackStep> steps) { this.steps = steps; }

    // F2
    public String getRpcDiscriminatorPath() { return rpcDiscriminatorPath; }
    public void setRpcDiscriminatorPath(String rpcDiscriminatorPath) { this.rpcDiscriminatorPath = rpcDiscriminatorPath; }
    public String getRpcDiscriminatorValue() { return rpcDiscriminatorValue; }
    public void setRpcDiscriminatorValue(String rpcDiscriminatorValue) { this.rpcDiscriminatorValue = rpcDiscriminatorValue; }

    // F3
    public String getDependsOnTemplate() { return dependsOnTemplate; }
    public void setDependsOnTemplate(String dependsOnTemplate) { this.dependsOnTemplate = dependsOnTemplate; }
    public String getDependsOnMatchPath() { return dependsOnMatchPath; }
    public void setDependsOnMatchPath(String dependsOnMatchPath) { this.dependsOnMatchPath = dependsOnMatchPath; }
    public String getDependsOnMatchVar() { return dependsOnMatchVar; }
    public void setDependsOnMatchVar(String dependsOnMatchVar) { this.dependsOnMatchVar = dependsOnMatchVar; }

    // F4
    public List<AssertionRule> getAssertions() { return assertions; }
    public void setAssertions(List<AssertionRule> assertions) { this.assertions = assertions; }
    public int getAssertionFailureStatus() { return assertionFailureStatus; }
    public void setAssertionFailureStatus(int assertionFailureStatus) { this.assertionFailureStatus = assertionFailureStatus; }
    public String getAssertionFailureBody() { return assertionFailureBody; }
    public void setAssertionFailureBody(String assertionFailureBody) { this.assertionFailureBody = assertionFailureBody; }

    // Hybrid variable mapping
    public boolean isAutoMapBody() { return autoMapBody; }
    public void setAutoMapBody(boolean autoMapBody) { this.autoMapBody = autoMapBody; }
}
