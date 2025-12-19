package tech.notification.service;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TemplateVariableRulesTest {

    private final TemplateVariableRules rules = new TemplateVariableRules();

    @Test
    void parseRequiredVariables_emptyOrNull_returnsEmpty() {
        assertThat(rules.parseRequiredVariables(null)).isEmpty();
        assertThat(rules.parseRequiredVariables("")).isEmpty();
        assertThat(rules.parseRequiredVariables("   ")).isEmpty();
    }

    @Test
    void parseRequiredVariables_validJsonArray_returnsList() {
        List<String> vars = rules.parseRequiredVariables("[\"firstName\",\"code\"]");
        assertThat(vars).containsExactly("firstName", "code");
    }

    @Test
    void parseRequiredVariables_invalidJson_returnsEmptyNotCrash() {
        List<String> vars = rules.parseRequiredVariables("{not-json}");
        assertThat(vars).isEmpty();
    }
}