package com.company.workflow.application;

import com.company.workflow.domain.TaskDefinition;
import com.company.workflow.domain.TaskInstance;
import com.company.workflow.domain.WorkflowDefinition;
import com.company.workflow.domain.WorkflowInstance;
import com.company.workflow.infrastructure.TaskDefinitionRepository;
import com.company.workflow.infrastructure.TaskInstanceRepository;
import com.company.workflow.infrastructure.WorkflowDefinitionRepository;
import com.company.workflow.infrastructure.WorkflowInstanceRepository;
import jakarta.persistence.EntityNotFoundException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class WorkflowExecutionEngineService implements WorkflowExecutionEngine {

    private static final String STATUS_RUNNING = "RUNNING";
    private static final String STATUS_COMPLETED = "COMPLETED";
    private static final String STATUS_FAILED = "FAILED";
    private static final String STATUS_SKIPPED = "SKIPPED";
    private static final String CONDITION_KEY = "condition";
    private static final String OUTPUT_CONFIG_KEY = "outputConfig";
    private static final String ERROR_HANDLING_CONFIG_KEY = "errorHandlingConfig";
    private static final String CONTINUE_ON_ERROR_KEY = "continueOnError";
    private static final String MERGE_WITH_CONTEXT_KEY = "mergeWithContext";
    private static final String TARGET_PATH_KEY = "targetPath";

    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final WorkflowInstanceRepository workflowInstanceRepository;
    private final TaskDefinitionRepository taskDefinitionRepository;
    private final TaskInstanceRepository taskInstanceRepository;
    private final TaskExecutorFactory taskExecutorFactory;
    private final ContextManager contextManager;
    private final ExpressionResolver expressionResolver;

    public WorkflowExecutionEngineService(
            WorkflowDefinitionRepository workflowDefinitionRepository,
            WorkflowInstanceRepository workflowInstanceRepository,
            TaskDefinitionRepository taskDefinitionRepository,
            TaskInstanceRepository taskInstanceRepository,
            TaskExecutorFactory taskExecutorFactory,
            ContextManager contextManager,
            ExpressionResolver expressionResolver
    ) {
        this.workflowDefinitionRepository = workflowDefinitionRepository;
        this.workflowInstanceRepository = workflowInstanceRepository;
        this.taskDefinitionRepository = taskDefinitionRepository;
        this.taskInstanceRepository = taskInstanceRepository;
        this.taskExecutorFactory = taskExecutorFactory;
        this.contextManager = contextManager;
        this.expressionResolver = expressionResolver;
    }

    @Override
    public WorkflowInstance startWorkflow(
            String workflowKey,
            String businessKey,
            Map<String, Object> initialContext,
            Map<String, Object> trigger
    ) {
        WorkflowDefinition workflowDefinition = workflowDefinitionRepository.findByWorkflowKey(workflowKey)
                .orElseThrow(() -> new EntityNotFoundException("WorkflowDefinition not found for workflowKey=" + workflowKey));

        WorkflowInstance workflowInstance = workflowInstanceRepository.save(WorkflowInstance.builder()
                .workflowDefinition(workflowDefinition)
                .businessKey(businessKey)
                .status(STATUS_RUNNING)
                .context(copyOf(initialContext))
                .build());

        contextManager.initContext(workflowInstance.getId(), initialContext);
        return executeWorkflow(workflowInstance.getId(), trigger);
    }

    @Override
    public WorkflowInstance executeWorkflow(UUID workflowInstanceId, Map<String, Object> trigger) {
        WorkflowInstance workflowInstance = workflowInstanceRepository.findById(workflowInstanceId)
                .orElseThrow(() -> new EntityNotFoundException("WorkflowInstance not found for id=" + workflowInstanceId));

        workflowInstance.setStatus(STATUS_RUNNING);
        workflowInstanceRepository.save(workflowInstance);

        List<TaskDefinition> taskDefinitions = taskDefinitionRepository
                .findByWorkflowDefinitionIdOrderByStepOrderAsc(workflowInstance.getWorkflowDefinition().getId());

        for (TaskDefinition taskDefinition : taskDefinitions) {
            Map<String, Object> currentContext = contextManager.getContext(workflowInstanceId);
            if (!evaluateCondition(taskDefinition, currentContext, trigger)) {
                saveTaskInstance(workflowInstance, taskDefinition, STATUS_SKIPPED, Map.of());
                continue;
            }

            TaskInstance taskInstance = saveTaskInstance(workflowInstance, taskDefinition, STATUS_RUNNING, Map.of());
            try {
                TaskExecutor taskExecutor = taskExecutorFactory.getExecutor(taskDefinition);
                Object result = taskExecutor.execute(taskDefinition, currentContext, safeMap(trigger));
                Map<String, Object> contextUpdate = buildContextUpdate(taskDefinition, result);
                if (!contextUpdate.isEmpty()) {
                    contextManager.mergeOutput(workflowInstanceId, contextUpdate);
                }
                taskInstance.setStatus(STATUS_COMPLETED);
                taskInstance.setContext(contextUpdate);
                taskInstanceRepository.save(taskInstance);
            } catch (RuntimeException exception) {
                taskInstance.setStatus(STATUS_FAILED);
                taskInstance.setContext(Map.of("error", exception.getMessage()));
                taskInstanceRepository.save(taskInstance);
                if (!shouldContinueOnError(taskDefinition)) {
                    workflowInstance.setStatus(STATUS_FAILED);
                    workflowInstance.setContext(contextManager.getContext(workflowInstanceId));
                    return workflowInstanceRepository.save(workflowInstance);
                }
            }
        }

        workflowInstance.setStatus(STATUS_COMPLETED);
        workflowInstance.setContext(contextManager.getContext(workflowInstanceId));
        return workflowInstanceRepository.save(workflowInstance);
    }

    private boolean evaluateCondition(TaskDefinition taskDefinition, Map<String, Object> context, Map<String, Object> trigger) {
        Object condition = taskDefinition.getScriptJson() == null ? null : taskDefinition.getScriptJson().get(CONDITION_KEY);
        if (condition == null) {
            return true;
        }
        if (condition instanceof Boolean booleanCondition) {
            return booleanCondition;
        }
        if (condition instanceof String expression && expression.startsWith("${") && expression.endsWith("}")) {
            return asBoolean(expressionResolver.resolve(expression, context, safeMap(trigger)));
        }
        return asBoolean(condition);
    }

    private boolean asBoolean(Object value) {
        if (value instanceof Boolean booleanValue) {
            return booleanValue;
        }
        if (value instanceof Number numberValue) {
            return numberValue.intValue() != 0;
        }
        if (value instanceof String stringValue) {
            return Boolean.parseBoolean(stringValue);
        }
        return value != null;
    }

    private Map<String, Object> buildContextUpdate(TaskDefinition taskDefinition, Object result) {
        Map<String, Object> scriptJson = safeMap(taskDefinition.getScriptJson());
        Map<String, Object> outputConfig = nestedMap(scriptJson.get(OUTPUT_CONFIG_KEY));
        if (outputConfig.containsKey(MERGE_WITH_CONTEXT_KEY) && !asBoolean(outputConfig.get(MERGE_WITH_CONTEXT_KEY))) {
            return Map.of();
        }

        String targetPath = stringValue(outputConfig.get(TARGET_PATH_KEY));
        if (targetPath != null && !targetPath.isBlank()) {
            return buildNestedMap(targetPath, result);
        }
        if (result instanceof Map<?, ?> resultMap) {
            Map<String, Object> copy = new LinkedHashMap<>();
            resultMap.forEach((key, value) -> copy.put(String.valueOf(key), value));
            return copy;
        }
        return Map.of("result", result);
    }

    private boolean shouldContinueOnError(TaskDefinition taskDefinition) {
        Map<String, Object> errorHandlingConfig = nestedMap(safeMap(taskDefinition.getScriptJson()).get(ERROR_HANDLING_CONFIG_KEY));
        return asBoolean(errorHandlingConfig.get(CONTINUE_ON_ERROR_KEY));
    }

    private TaskInstance saveTaskInstance(
            WorkflowInstance workflowInstance,
            TaskDefinition taskDefinition,
            String status,
            Map<String, Object> context
    ) {
        return taskInstanceRepository.save(TaskInstance.builder()
                .workflowInstance(workflowInstance)
                .taskDefinition(taskDefinition)
                .status(status)
                .context(copyOf(context))
                .build());
    }

    private Map<String, Object> buildNestedMap(String path, Object value) {
        String[] segments = path.split("\\.");
        Map<String, Object> root = new LinkedHashMap<>();
        Map<String, Object> current = root;
        for (int index = 0; index < segments.length - 1; index++) {
            Map<String, Object> nested = new LinkedHashMap<>();
            current.put(segments[index], nested);
            current = nested;
        }
        current.put(segments[segments.length - 1], value);
        return root;
    }

    private Map<String, Object> nestedMap(Object value) {
        if (value instanceof Map<?, ?> mapValue) {
            Map<String, Object> copy = new LinkedHashMap<>();
            mapValue.forEach((key, nestedValue) -> copy.put(String.valueOf(key), nestedValue));
            return copy;
        }
        return Map.of();
    }

    private String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private Map<String, Object> copyOf(Map<String, Object> source) {
        return new LinkedHashMap<>(safeMap(source));
    }

    private Map<String, Object> safeMap(Map<String, Object> source) {
        return source == null ? Map.of() : source;
    }
}
