package tech.notification.service;


import tech.notification.enums.Channel;

import java.util.List;
import java.util.Map;

public class ValidationException extends RuntimeException {
    private final String templateKey;
    private final Map<Channel, List<String>> detailsByChannel;

    public ValidationException(String templateKey, Map<Channel, List<String>> detailsByChannel) {
        super("Validation failed");
        this.templateKey = templateKey;
        this.detailsByChannel = detailsByChannel;
    }

    public String getTemplateKey() { return templateKey; }
    public Map<Channel, List<String>> getDetailsByChannel() { return detailsByChannel; }
}