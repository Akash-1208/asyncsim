package com.asyncsim.service;

import com.asyncsim.entity.SimulationTemplate;
import com.asyncsim.entity.TriggerHttpMethod;
import com.asyncsim.repository.TemplateRepository;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.AntPathMatcher;

import java.util.Map;
import java.util.Optional;

/**
 * Matches an incoming request to a {@link SimulationTemplate} using:
 * <ol>
 *   <li>HTTP method match</li>
 *   <li>Ant-pattern path match on {@code triggerPath}</li>
 *   <li>F2 - RPC discriminator: if the template has {@code rpcDiscriminatorPath} configured,
 *       the value at that JSONPath in the request body must equal {@code rpcDiscriminatorValue}</li>
 * </ol>
 *
 * <p>Templates without a discriminator configured continue to match on method + path only,
 * preserving full backward compatibility.
 */
@Service
public class VendorTriggerService {
    private static final Logger log = LoggerFactory.getLogger(VendorTriggerService.class);

    private final TemplateRepository templateRepository;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    public VendorTriggerService(TemplateRepository templateRepository) {
        this.templateRepository = templateRepository;
    }

    /**
     * Finds the best matching template for the given method, path, and request body.
     *
     * @param method      the HTTP method of the incoming request
     * @param path        the request URI
     * @param requestBody the raw request body (may be null for GET/DELETE); used only
     *                    for RPC discriminator matching when configured
     * @return the matched template and extracted path variables, or empty if no match
     */
    public Optional<MatchedTemplate> find(TriggerHttpMethod method, String path, String requestBody) {
        var templates = templateRepository.findWithStepsByTriggerHttpMethod(method);
        log.info("Searching vendor trigger method={} path={} candidates={}", method, path, templates.size());

        return templates.stream()
                .filter(template -> template.getTriggerPath() != null
                        && pathMatcher.match(template.getTriggerPath(), path))
                .filter(template -> matchesRpcDiscriminator(template, requestBody))
                .findFirst()
                .map(template -> new MatchedTemplate(
                        template,
                        pathMatcher.extractUriTemplateVariables(template.getTriggerPath(), path)
                ));
    }

    // -- Internal -------------------------------------------------------------

    /**
     * Returns {@code true} if the template has no RPC discriminator configured,
     * or if the discriminator JSONPath in the request body matches the expected value.
     */
    private boolean matchesRpcDiscriminator(SimulationTemplate template, String requestBody) {
        String discriminatorPath  = template.getRpcDiscriminatorPath();
        String discriminatorValue = template.getRpcDiscriminatorValue();

        // No discriminator configured - always matches.
        if (discriminatorPath == null || discriminatorPath.isBlank()) {
            return true;
        }

        // No request body to inspect - cannot match a discriminator.
        if (requestBody == null || requestBody.isBlank()) {
            log.debug(
                    "RPC discriminator check skipped - no request body template={} discriminatorPath={}",
                    template.getName(), discriminatorPath
            );
            return false;
        }

        try {
            Object extracted = JsonPath.read(requestBody, discriminatorPath);
            String actual = extracted == null ? "" : String.valueOf(extracted);
            boolean matches = actual.equals(discriminatorValue);
            if (!matches) {
                log.debug(
                        "RPC discriminator mismatch template={} path={} expected={} actual={}",
                        template.getName(), discriminatorPath, discriminatorValue, actual
                );
            }
            return matches;
        } catch (PathNotFoundException ex) {
            log.debug(
                    "RPC discriminator path not found in body template={} path={}",
                    template.getName(), discriminatorPath
            );
            return false;
        } catch (Exception ex) {
            log.warn(
                    "RPC discriminator evaluation error template={} path={} error={}",
                    template.getName(), discriminatorPath, ex.getMessage()
            );
            return false;
        }
    }

    public record MatchedTemplate(SimulationTemplate template, Map<String, String> pathVariables) {
    }
}
