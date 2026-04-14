package com.company.workflow.application;

import com.company.workflow.domain.ExecutionContext;
import java.util.Map;
import java.util.UUID;

public interface ContextManager {

    ExecutionContext initContext(UUID workflowInstanceId, Map<String, Object> initialContext);

    ExecutionContext mergeOutput(UUID workflowInstanceId, Map<String, Object> output);

    Map<String, Object> getContext(UUID workflowInstanceId);
}
