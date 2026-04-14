package com.company.workflow.application;

import com.company.workflow.domain.TaskInstance;
import com.company.workflow.domain.WorkflowInstance;
import java.util.List;
import java.util.UUID;

public interface WorkflowInstanceQueryService {

    WorkflowInstance getInstance(UUID workflowInstanceId);

    List<TaskInstance> getTasks(UUID workflowInstanceId);
}
