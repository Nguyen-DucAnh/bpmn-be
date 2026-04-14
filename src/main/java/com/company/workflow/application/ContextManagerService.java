package com.company.workflow.application;

import com.company.workflow.domain.ExecutionContext;
import com.company.workflow.domain.WorkflowInstance;
import com.company.workflow.infrastructure.ExecutionContextRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.EntityManager;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ContextManagerService implements ContextManager {

    private final ExecutionContextRepository executionContextRepository;
    private final EntityManager entityManager;

    public ContextManagerService(ExecutionContextRepository executionContextRepository, EntityManager entityManager) {
        this.executionContextRepository = executionContextRepository;
        this.entityManager = entityManager;
    }

    @Override
    public ExecutionContext initContext(UUID workflowInstanceId, Map<String, Object> initialContext) {
        return executionContextRepository.findByWorkflowInstanceId(workflowInstanceId)
                .orElseGet(() -> executionContextRepository.save(ExecutionContext.builder()
                        .workflowInstance(entityManager.getReference(WorkflowInstance.class, workflowInstanceId))
                        .context(copyOf(initialContext))
                        .build()));
    }

    @Override
    public ExecutionContext mergeOutput(UUID workflowInstanceId, Map<String, Object> output) {
        ExecutionContext executionContext = executionContextRepository.findByWorkflowInstanceId(workflowInstanceId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "ExecutionContext not found for workflowInstanceId=" + workflowInstanceId));

        Map<String, Object> mergedContext = new LinkedHashMap<>(executionContext.getContext());
        mergedContext.putAll(copyOf(output));
        executionContext.setContext(mergedContext);
        return executionContextRepository.save(executionContext);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> getContext(UUID workflowInstanceId) {
        return executionContextRepository.findByWorkflowInstanceId(workflowInstanceId)
                .map(ExecutionContext::getContext)
                .map(ContextManagerService::copyOf)
                .orElseThrow(() -> new EntityNotFoundException(
                        "ExecutionContext not found for workflowInstanceId=" + workflowInstanceId));
    }

    private static Map<String, Object> copyOf(Map<String, Object> source) {
        return source == null ? new LinkedHashMap<>() : new LinkedHashMap<>(source);
    }
}
