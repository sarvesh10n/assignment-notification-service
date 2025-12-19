package tech.notification.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

@Component
public class TemplateVariableRules {
    private final ObjectMapper objectMapper;
    private static final Logger log = LoggerFactory.getLogger(TemplateVariableRules.class);

    public TemplateVariableRules() {
        this.objectMapper = new ObjectMapper();
    }

    public List<String> parseRequiredVariables(String requiredVariablesJson) {
        if (requiredVariablesJson == null || requiredVariablesJson.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(requiredVariablesJson, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            log.error("Invalid required_variables JSON in template", e);
            return List.of();
        }
    }
}