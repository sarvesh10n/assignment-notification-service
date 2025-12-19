package tech.notification.testsupport;

import org.junit.jupiter.api.extension.ConditionEvaluationResult;
import org.junit.jupiter.api.extension.ExecutionCondition;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.testcontainers.DockerClientFactory;

public class RequiresDockerCondition implements ExecutionCondition {

    @Override
    public ConditionEvaluationResult evaluateExecutionCondition(ExtensionContext context) {
        try {
            DockerClientFactory.instance().client(); // triggers strategy detection
            return ConditionEvaluationResult.enabled("Docker available");
        } catch (Throwable ex) {
            return ConditionEvaluationResult.disabled("Docker not available for Testcontainers: " + ex.getMessage());
        }
    }
}