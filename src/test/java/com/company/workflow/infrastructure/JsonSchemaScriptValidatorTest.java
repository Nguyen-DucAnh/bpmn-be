package com.company.workflow.infrastructure;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class JsonSchemaScriptValidatorTest {

    private JsonSchemaScriptValidator validator;

    @BeforeEach
    void setUp() {
        validator = new JsonSchemaScriptValidator(new ObjectMapper());
    }

    @Test
    void acceptsValidScript() {
        Map<String, Object> script = Map.of(
                "language", "http",
                "entrypoint", "lookupOrder",
                "apiConfig", Map.of(
                        "method", "GET",
                        "url", "https://api.example.com/orders/${context.orderId}"));

        assertThatCode(() -> validator.validate(script)).doesNotThrowAnyException();
    }

    @Test
    void rejectsScriptMissingRequiredFields() {
        Map<String, Object> script = Map.of("language", "http");

        assertThatThrownBy(() -> validator.validate(script))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("entrypoint");
    }

    @Test
    void rejectsUnsupportedHttpMethod() {
        Map<String, Object> script = Map.of(
                "language", "http",
                "entrypoint", "lookupOrder",
                "apiConfig", Map.of(
                        "method", "PUT",
                        "url", "https://api.example.com/orders/1"));

        assertThatThrownBy(() -> validator.validate(script))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("GET")
                .hasMessageContaining("POST");
    }
}
