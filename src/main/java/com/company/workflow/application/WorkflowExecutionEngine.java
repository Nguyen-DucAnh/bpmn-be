package com.company.workflow.application;

import com.company.workflow.domain.WorkflowInstance;
import java.util.Map;
import java.util.UUID;

public interface WorkflowExecutionEngine {

    WorkflowInstance startWorkflow(String workflowKey, String businessKey, Map<String, Object> initialContext, Map<String, Object> trigger);

    WorkflowInstance executeWorkflow(UUID workflowInstanceId, Map<String, Object> trigger);
}
