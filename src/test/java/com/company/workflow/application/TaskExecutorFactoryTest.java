package com.company.workflow.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.company.workflow.domain.TaskDefinition;
import java.util.List;
import org.junit.jupiter.api.Test;

class TaskExecutorFactoryTest {

    @Test
    void returnsExecutorMatchingTaskDefinitionType() {
        TaskExecutor apiExecutor = mock(TaskExecutor.class);
        when(apiExecutor.supports("API_CALL")).thenReturn(true);

        TaskExecutorFactory factory = new TaskExecutorFactory(List.of(apiExecutor));

        TaskExecutor executor = factory.getExecutor(TaskDefinition.builder().type("API_CALL").build());

        assertThat(executor).isSameAs(apiExecutor);
    }

    @Test
    void throwsWhenExecutorMissing() {
        TaskExecutor apiExecutor = mock(TaskExecutor.class);
        when(apiExecutor.supports("SCRIPT")).thenReturn(false);

        TaskExecutorFactory factory = new TaskExecutorFactory(List.of(apiExecutor));

        assertThatThrownBy(() -> factory.getExecutor("SCRIPT"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("No TaskExecutor found");
    }
}
