package com.company.workflow.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.company.workflow.domain.TaskDefinition;
import com.company.workflow.domain.TaskInstance;
import com.company.workflow.domain.WorkflowDefinition;
import com.company.workflow.domain.WorkflowInstance;
import com.company.workflow.infrastructure.TaskDefinitionRepository;
import com.company.workflow.infrastructure.TaskInstanceRepository;
import com.company.workflow.infrastructure.WorkflowDefinitionRepository;
import com.company.workflow.infrastructure.WorkflowInstanceRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WorkflowExecutionEngineServiceTest {

    @Mock
    private WorkflowDefinitionRepository workflowDefinitionRepository;

    @Mock
    private WorkflowInstanceRepository workflowInstanceRepository;

    @Mock
    private TaskDefinitionRepository taskDefinitionRepository;

    @Mock
    private TaskInstanceRepository taskInstanceRepository;

    @Mock
    private TaskExecutorFactory taskExecutorFactory;

    @Mock
    private ContextManager contextManager;

    @Mock
    private ExpressionResolver expressionResolver;

    @Mock
    private TaskExecutor taskExecutor;

    private WorkflowExecutionEngineService workflowExecutionEngineService;

    @BeforeEach
    void setUp() {
        workflowExecutionEngineService = new WorkflowExecutionEngineService(
                workflowDefinitionRepository,
                workflowInstanceRepository,
                taskDefinitionRepository,
                taskInstanceRepository,
                taskExecutorFactory,
                contextManager,
                expressionResolver);

        lenient().when(taskInstanceRepository.save(any(TaskInstance.class))).thenAnswer(invocation -> invocation.getArgument(0));
        lenient().when(workflowInstanceRepository.save(any(WorkflowInstance.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void startWorkflowCreatesInstanceAndExecutesTasks() {
        UUID workflowDefinitionId = UUID.randomUUID();
        UUID workflowInstanceId = UUID.randomUUID();
        WorkflowDefinition workflowDefinition = WorkflowDefinition.builder()
                .id(workflowDefinitionId)
                .workflowKey("order-flow")
                .build();
        WorkflowInstance workflowInstance = WorkflowInstance.builder()
                .id(workflowInstanceId)
                .workflowDefinition(workflowDefinition)
                .status("RUNNING")
                .build();
        TaskDefinition taskDefinition = TaskDefinition.builder()
                .id(UUID.randomUUID())
                .type("API_CALL")
                .scriptJson(Map.of("outputConfig", Map.of("targetPath", "api.result", "mergeWithContext", true)))
                .build();

        when(workflowDefinitionRepository.findByWorkflowKey("order-flow")).thenReturn(Optional.of(workflowDefinition));
        when(workflowInstanceRepository.save(any(WorkflowInstance.class))).thenReturn(workflowInstance, workflowInstance, workflowInstance);
        when(taskDefinitionRepository.findByWorkflowDefinitionIdOrderByStepOrderAsc(workflowDefinitionId))
                .thenReturn(List.of(taskDefinition));
        when(workflowInstanceRepository.findById(workflowInstanceId)).thenReturn(Optional.of(workflowInstance));
        when(contextManager.getContext(workflowInstanceId)).thenReturn(Map.of("orderId", "ORD-1"), Map.of("api", Map.of("result", "ok")));
        when(taskExecutorFactory.getExecutor(taskDefinition)).thenReturn(taskExecutor);
        when(taskExecutor.execute(eq(taskDefinition), eq(Map.of("orderId", "ORD-1")), eq(Map.of("source", "web"))))
                .thenReturn("ok");

        WorkflowInstance result = workflowExecutionEngineService.startWorkflow(
                "order-flow",
                "BK-1",
                Map.of("orderId", "ORD-1"),
                Map.of("source", "web"));

        assertThat(result.getStatus()).isEqualTo("COMPLETED");
        verify(contextManager).initContext(workflowInstanceId, Map.of("orderId", "ORD-1"));
        verify(contextManager).mergeOutput(workflowInstanceId, Map.of("api", Map.of("result", "ok")));
    }

    @Test
    void executeWorkflowSkipsTaskWhenConditionIsFalse() {
        UUID workflowDefinitionId = UUID.randomUUID();
        UUID workflowInstanceId = UUID.randomUUID();
        WorkflowDefinition workflowDefinition = WorkflowDefinition.builder().id(workflowDefinitionId).build();
        WorkflowInstance workflowInstance = WorkflowInstance.builder()
                .id(workflowInstanceId)
                .workflowDefinition(workflowDefinition)
                .status("RUNNING")
                .build();
        TaskDefinition taskDefinition = TaskDefinition.builder()
                .id(UUID.randomUUID())
                .type("API_CALL")
                .scriptJson(Map.of("condition", "${trigger.enabled}"))
                .build();

        when(workflowInstanceRepository.findById(workflowInstanceId)).thenReturn(Optional.of(workflowInstance));
        when(taskDefinitionRepository.findByWorkflowDefinitionIdOrderByStepOrderAsc(workflowDefinitionId))
                .thenReturn(List.of(taskDefinition));
        when(contextManager.getContext(workflowInstanceId)).thenReturn(Map.of());
        when(expressionResolver.resolve("${trigger.enabled}", Map.of(), Map.of("enabled", false))).thenReturn(false);

        WorkflowInstance result = workflowExecutionEngineService.executeWorkflow(workflowInstanceId, Map.of("enabled", false));

        assertThat(result.getStatus()).isEqualTo("COMPLETED");
        verify(taskExecutorFactory, never()).getExecutor(any(TaskDefinition.class));
    }

    @Test
    void executeWorkflowMarksWorkflowFailedWhenTaskFails() {
        UUID workflowDefinitionId = UUID.randomUUID();
        UUID workflowInstanceId = UUID.randomUUID();
        WorkflowDefinition workflowDefinition = WorkflowDefinition.builder().id(workflowDefinitionId).build();
        WorkflowInstance workflowInstance = WorkflowInstance.builder()
                .id(workflowInstanceId)
                .workflowDefinition(workflowDefinition)
                .status("RUNNING")
                .build();
        TaskDefinition taskDefinition = TaskDefinition.builder()
                .id(UUID.randomUUID())
                .type("API_CALL")
                .scriptJson(Map.of(
                        "errorHandlingConfig", Map.of("continueOnError", false),
                        "outputConfig", Map.of("targetPath", "api.result", "mergeWithContext", true)))
                .build();

        when(workflowInstanceRepository.findById(workflowInstanceId)).thenReturn(Optional.of(workflowInstance));
        when(taskDefinitionRepository.findByWorkflowDefinitionIdOrderByStepOrderAsc(workflowDefinitionId))
                .thenReturn(List.of(taskDefinition));
        when(contextManager.getContext(workflowInstanceId)).thenReturn(Map.of("orderId", "ORD-1"));
        when(taskExecutorFactory.getExecutor(taskDefinition)).thenReturn(taskExecutor);
        when(taskExecutor.execute(eq(taskDefinition), eq(Map.of("orderId", "ORD-1")), eq(Map.of("source", "web"))))
                .thenThrow(new IllegalStateException("call failed"));

        WorkflowInstance result = workflowExecutionEngineService.executeWorkflow(workflowInstanceId, Map.of("source", "web"));

        assertThat(result.getStatus()).isEqualTo("FAILED");
        verify(contextManager, never()).mergeOutput(eq(workflowInstanceId), any(Map.class));
    }

    @Test
    void executeWorkflowContinuesWhenContinueOnErrorIsTrue() {
        UUID workflowDefinitionId = UUID.randomUUID();
        UUID workflowInstanceId = UUID.randomUUID();
        WorkflowDefinition workflowDefinition = WorkflowDefinition.builder().id(workflowDefinitionId).build();
        WorkflowInstance workflowInstance = WorkflowInstance.builder()
                .id(workflowInstanceId)
                .workflowDefinition(workflowDefinition)
                .status("RUNNING")
                .build();
        TaskDefinition failingTask = TaskDefinition.builder()
                .id(UUID.randomUUID())
                .type("API_CALL")
                .scriptJson(Map.of("errorHandlingConfig", Map.of("continueOnError", true)))
                .build();
        TaskDefinition succeedingTask = TaskDefinition.builder()
                .id(UUID.randomUUID())
                .type("API_CALL")
                .scriptJson(Map.of("outputConfig", Map.of("targetPath", "api.result", "mergeWithContext", true)))
                .build();

        when(workflowInstanceRepository.findById(workflowInstanceId)).thenReturn(Optional.of(workflowInstance));
        when(taskDefinitionRepository.findByWorkflowDefinitionIdOrderByStepOrderAsc(workflowDefinitionId))
                .thenReturn(List.of(failingTask, succeedingTask));
        when(contextManager.getContext(workflowInstanceId))
                .thenReturn(Map.of("orderId", "ORD-1"), Map.of("orderId", "ORD-1"), Map.of("api", Map.of("result", "ok")));
        when(taskExecutorFactory.getExecutor(failingTask)).thenReturn(taskExecutor);
        when(taskExecutorFactory.getExecutor(succeedingTask)).thenReturn(taskExecutor);
        when(taskExecutor.execute(eq(failingTask), eq(Map.of("orderId", "ORD-1")), eq(Map.of("source", "web"))))
                .thenThrow(new IllegalStateException("temporary"));
        when(taskExecutor.execute(eq(succeedingTask), eq(Map.of("orderId", "ORD-1")), eq(Map.of("source", "web"))))
                .thenReturn("ok");

        WorkflowInstance result = workflowExecutionEngineService.executeWorkflow(workflowInstanceId, Map.of("source", "web"));

        assertThat(result.getStatus()).isEqualTo("COMPLETED");
        verify(contextManager).mergeOutput(workflowInstanceId, Map.of("api", Map.of("result", "ok")));
    }
}
