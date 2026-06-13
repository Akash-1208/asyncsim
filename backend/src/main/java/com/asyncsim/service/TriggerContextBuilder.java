package com.asyncsim.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class TriggerContextBuilder {
    private final ObjectMapper objectMapper;

    public TriggerContextBuilder(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public String build(String templateName, String body, HttpServletRequest request, Map<String, String> pathVariables) {
        Map<String, Object> context = new LinkedHashMap<>();
        Map<String, Object> bodyMap = parseBody(body);
        context.putAll(bodyMap);
        context.put("body", bodyMap);
        context.put("query", extractQueryParams(request));
        context.put("path", Map.of(
                "raw", URLDecoder.decode(request.getRequestURI(), StandardCharsets.UTF_8),
                "variables", pathVariables
        ));
        context.put("method", request.getMethod());
        context.put("templateName", templateName);
        try {
            return objectMapper.writeValueAsString(context);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Unable to build trigger payload");
        }
    }

    private Map<String, Object> parseBody(String body) {
        if (body == null || body.isBlank()) {
            return new LinkedHashMap<>();
        }
        try {
            return objectMapper.readValue(body, new TypeReference<>() {
            });
        } catch (JsonProcessingException ex) {
            return new LinkedHashMap<>(Map.of("raw", body));
        }
    }

    private Map<String, Object> extractQueryParams(HttpServletRequest request) {
        Map<String, Object> query = new LinkedHashMap<>();
        request.getParameterMap().forEach((key, values) -> {
            if (values.length == 1) {
                query.put(key, values[0]);
            } else {
                query.put(key, List.of(values));
            }
        });
        return query;
    }
}
