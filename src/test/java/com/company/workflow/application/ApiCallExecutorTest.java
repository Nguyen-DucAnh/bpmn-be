package com.company.workflow.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.company.workflow.domain.TaskDefinition;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ApiCallExecutorTest {

    @Mock
    private ApiCallerService apiCallerService;

    private ApiCallExecutor apiCallExecutor;

    @BeforeEach
    void setUp() {
        apiCallExecutor = new ApiCallExecutor(apiCallerService, new ObjectMapper());
    }

    @Test
    void supportsApiCallTaskType() {
        assertThat(apiCallExecutor.supports("API_CALL")).isTrue();
        assertThat(apiCallExecutor.supports("api_call")).isTrue();
        assertThat(apiCallExecutor.supports("SCRIPT")).isFalse();
    }

    @Test
    void executesApiCallFromTaskScriptJson() {
        TaskDefinition taskDefinition = TaskDefinition.builder()
                .type("API_CALL")
                .scriptJson(Map.of(
                        "language", "http",
                        "entrypoint", "lookupOrder",
                        "arguments", Map.of("orderId", "${context.orderId}"),
                        "apiConfig", Map.of(
                                "method", "GET",
                                "url", "https://example.test/orders/${context.orderId}",
                                "headers", Map.of()),
                        "outputConfig", Map.of(
                                "targetPath", "order",
                                "format", "json",
                                "jsonPath", "$.data"),
                        "errorHandlingConfig", Map.of(
                                "strategy", "RETRY",
                                "maxRetries", 1,
                                "retryDelayMs", 10,
                                "continueOnError", false)))
                .build();

        when(apiCallerService.call(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyMap(), org.mockito.ArgumentMatchers.anyMap()))
                .thenReturn(Map.of("id", "ORD-1"));

        Object result = apiCallExecutor.execute(
                taskDefinition,
                Map.of("orderId", "ORD-1"),
                Map.of("source", "portal"));

        assertThat(result).isEqualTo(Map.of("id", "ORD-1"));
        verify(apiCallerService).call(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyMap(), org.mockito.ArgumentMatchers.anyMap());
    }

    @Test
    void rejectsUnsupportedTaskType() {
        TaskDefinition taskDefinition = TaskDefinition.builder()
                .type("SCRIPT")
                .scriptJson(Map.of())
                .build();

        assertThatThrownBy(() -> apiCallExecutor.execute(taskDefinition, Map.of(), Map.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported task type");
    }
}
