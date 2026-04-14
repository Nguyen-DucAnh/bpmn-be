package com.company.workflow.infrastructure;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class HostUrlAllowlistValidatorTest {

    @Test
    void acceptsAllowlistedHttpsHost() {
        HostUrlAllowlistValidator validator = new HostUrlAllowlistValidator(java.util.List.of("example.com"));

        assertThatCode(() -> validator.validate("https://api.example.com/orders"))
                .doesNotThrowAnyException();
    }

    @Test
    void rejectsNonAllowlistedHost() {
        HostUrlAllowlistValidator validator = new HostUrlAllowlistValidator(java.util.List.of("example.com"));

        assertThatThrownBy(() -> validator.validate("https://evil.com/orders"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not allowlisted");
    }

    @Test
    void rejectsUnsupportedScheme() {
        HostUrlAllowlistValidator validator = new HostUrlAllowlistValidator(java.util.List.of("example.com"));

        assertThatThrownBy(() -> validator.validate("ftp://example.com/file"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Only http and https");
    }
}
