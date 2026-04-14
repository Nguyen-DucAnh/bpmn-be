package com.company.workflow.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SafeExpressionResolverTest {

    private SafeExpressionResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new SafeExpressionResolver();
    }

    @Test
    void resolvesContextPath() {
        Object result = resolver.resolve(
                "${context.customer.id}",
                Map.of("customer", Map.of("id", "CUST-1")),
                Map.of());

        assertThat(result).isEqualTo("CUST-1");
    }

    @Test
    void resolvesTriggerPath() {
        Object result = resolver.resolve(
                "${trigger.eventType}",
                Map.of(),
                Map.of("eventType", "ORDER_CREATED"));

        assertThat(result).isEqualTo("ORDER_CREATED");
    }

    @Test
    void resolvesTemplateWithoutExecutingCode() {
        String result = resolver.resolveTemplate(
                "Order ${context.orderNo} from ${trigger.source}",
                Map.of("orderNo", "SO-100"),
                Map.of("source", "web"));

        assertThat(result).isEqualTo("Order SO-100 from web");
    }

    @Test
    void returnsEmptyStringForMissingTemplateValue() {
        String result = resolver.resolveTemplate(
                "Missing=${context.unknown}",
                Map.of(),
                Map.of());

        assertThat(result).isEqualTo("Missing=");
    }

    @Test
    void rejectsUnsupportedExpressions() {
        assertThatThrownBy(() -> resolver.resolve("${T(java.lang.Runtime).getRuntime()}", Map.of(), Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported expression");
    }
}
