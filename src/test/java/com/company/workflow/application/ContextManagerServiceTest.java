package com.company.workflow.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.company.workflow.domain.ExecutionContext;
import com.company.workflow.domain.WorkflowInstance;
import com.company.workflow.infrastructure.ExecutionContextRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ContextManagerServiceTest {

    @Mock
    private ExecutionContextRepository executionContextRepository;

    @Mock
    private EntityManager entityManager;

    private ContextManagerService contextManagerService;

    @BeforeEach
    void setUp() {
        contextManagerService = new ContextManagerService(executionContextRepository, entityManager);
    }

    @Test
    void initContextCreatesExecutionContextWhenMissing() {
        UUID workflowInstanceId = UUID.randomUUID();
        WorkflowInstance workflowInstance = WorkflowInstance.builder().id(workflowInstanceId).build();
        ExecutionContext savedContext = ExecutionContext.builder()
                .id(UUID.randomUUID())
                .workflowInstance(workflowInstance)
                .context(Map.of("approved", true))
                .build();

        when(executionContextRepository.findByWorkflowInstanceId(workflowInstanceId)).thenReturn(Optional.empty());
        when(entityManager.getReference(WorkflowInstance.class, workflowInstanceId)).thenReturn(workflowInstance);
        when(executionContextRepository.save(any(ExecutionContext.class))).thenReturn(savedContext);

        ExecutionContext result = contextManagerService.initContext(workflowInstanceId, Map.of("approved", true));

        assertThat(result).isSameAs(savedContext);
        verify(executionContextRepository).save(any(ExecutionContext.class));
    }

    @Test
    void mergeOutputOverwritesExistingKeys() {
        UUID workflowInstanceId = UUID.randomUUID();
        ExecutionContext executionContext = ExecutionContext.builder()
                .id(UUID.randomUUID())
                .context(Map.of("status", "PENDING", "attempts", 1))
                .build();

        when(executionContextRepository.findByWorkflowInstanceId(workflowInstanceId))
                .thenReturn(Optional.of(executionContext));
        when(executionContextRepository.save(any(ExecutionContext.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ExecutionContext result = contextManagerService.mergeOutput(
                workflowInstanceId,
                Map.of("status", "DONE", "result", "ok"));

        assertThat(result.getContext()).containsEntry("status", "DONE");
        assertThat(result.getContext()).containsEntry("attempts", 1);
        assertThat(result.getContext()).containsEntry("result", "ok");
    }

    @Test
    void getContextThrowsWhenMissing() {
        UUID workflowInstanceId = UUID.randomUUID();
        when(executionContextRepository.findByWorkflowInstanceId(workflowInstanceId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> contextManagerService.getContext(workflowInstanceId))
                .isInstanceOf(EntityNotFoundException.class)
                .hasMessageContaining(workflowInstanceId.toString());
    }
}
