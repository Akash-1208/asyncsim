package com.asyncsim.service;

import com.asyncsim.entity.SimulationRun;
import com.asyncsim.entity.SimulationTemplate;
import com.asyncsim.repository.SimulationRunRepository;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Resolves a prior {@link SimulationRun} that the current template depends on (F3).
 *
 * <p>When a template declares {@code dependsOnTemplate}, this service locates the
 * most recent run of that linked template whose {@code extractedVariables} contains
 * a matching value for the configured variable. The matched run's variables are then
 * merged into the current run's context so its callback payloads can reference them.
 *
 * <h3>Configuration fields on {@link SimulationTemplate}</h3>
 * <ul>
 *   <li>{@code dependsOnTemplate}   - name of the template whose run to look up</li>
 *   <li>{@code dependsOnMatchPath}  - JSONPath into the CURRENT request body to extract the lookup value
 *                                     (e.g. {@code $.params.missionId})</li>
 *   <li>{@code dependsOnMatchVar}   - variable key in the PRIOR run's {@code extractedVariables}
 *                                     that must equal the extracted lookup value
 *                                     (e.g. {@code missionId})</li>
 * </ul>
 *
 * <p>If only {@code dependsOnTemplate} is set (no match path/var), the most recent
 * run of that template is returned regardless of variable values - useful for simple
 * sequential testing.
 */
@Component
public class DependencyResolver {

    private static final Logger log = LoggerFactory.getLogger(DependencyResolver.class);

    private final SimulationRunRepository runRepository;

    public DependencyResolver(SimulationRunRepository runRepository) {
        this.runRepository = runRepository;
    }

    /**
     * Resolves the prior run that {@code template} depends on.
     *
     * @param template    the current template being triggered
     * @param requestBody the trigger context JSON (from {@link TriggerContextBuilder})
     * @return the resolved prior run, or {@link Optional#empty()} if none found
     * @throws IllegalArgumentException if the match path is configured but the value
     *                                  cannot be extracted from the request body
     */
    public Optional<SimulationRun> resolve(SimulationTemplate template, String requestBody) {
        String dependsOn = template.getDependsOnTemplate();
        if (dependsOn == null || dependsOn.isBlank()) {
            return Optional.empty();
        }

        String matchPath = template.getDependsOnMatchPath();
        String matchVar  = template.getDependsOnMatchVar();

        // If match path and var are both configured, do a variable-based lookup.
        if (matchPath != null && !matchPath.isBlank()
                && matchVar != null && !matchVar.isBlank()) {
            String matchValue = extractMatchValue(matchPath, requestBody);
            log.info(
                    "DependencyResolver: looking up prior run templateName={} matchVar={} matchValue={}",
                    dependsOn, matchVar, matchValue
            );
            Optional<SimulationRun> run = runRepository.findLatestByTemplateNameAndVariable(
                    dependsOn, matchVar, matchValue
            );
            if (run.isEmpty()) {
                log.warn(
                        "DependencyResolver: no prior run found for templateName={} matchVar={} matchValue={}",
                        dependsOn, matchVar, matchValue
                );
            } else {
                log.info(
                        "DependencyResolver: resolved prior runId={} templateName={}",
                        run.get().getId(), dependsOn
                );
            }
            return run;
        }

        // Fallback: return the most recent run of the linked template regardless of variables.
        log.info("DependencyResolver: falling back to latest run of templateName={}", dependsOn);
        Optional<SimulationRun> run = runRepository.findLatestByTemplateName(dependsOn);
        if (run.isEmpty()) {
            log.warn("DependencyResolver: no prior run found for templateName={}", dependsOn);
        } else {
            log.info("DependencyResolver: resolved latest runId={} templateName={}", run.get().getId(), dependsOn);
        }
        return run;
    }

    // -- Internal -------------------------------------------------------------

    private String extractMatchValue(String jsonPath, String requestBody) {
        try {
            Object value = JsonPath.read(requestBody, jsonPath);
            if (value == null) {
                throw new IllegalArgumentException(
                        "Dependency match path '" + jsonPath + "' resolved to null - cannot perform lookup"
                );
            }
            return String.valueOf(value);
        } catch (PathNotFoundException ex) {
            throw new IllegalArgumentException(
                    "Dependency match path '" + jsonPath + "' was not found in the request body. "
                    + "Ensure the request contains the expected field."
            );
        }
    }
}