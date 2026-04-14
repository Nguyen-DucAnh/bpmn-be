package com.company.workflow.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;

@ExtendWith(MockitoExtension.class)
class EnvironmentSecretProviderTest {

    @Mock
    private Environment environment;

    @Test
    void returnsSecretWhenPresent() {
        when(environment.getProperty("workflow.api.token")).thenReturn("secret-value");
        EnvironmentSecretProvider secretProvider = new EnvironmentSecretProvider(environment);

        assertThat(secretProvider.getSecret("workflow.api.token")).isEqualTo("secret-value");
    }

    @Test
    void throwsWhenSecretMissing() {
        when(environment.getProperty("workflow.api.token")).thenReturn(null);
        EnvironmentSecretProvider secretProvider = new EnvironmentSecretProvider(environment);

        assertThatThrownBy(() -> secretProvider.getSecret("workflow.api.token"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Secret not found");
    }
}
