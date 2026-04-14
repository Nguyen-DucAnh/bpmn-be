package com.company.workflow.application;

import com.company.workflow.domain.TaskDefinition;
import java.util.Map;

public interface TaskExecutor {

    boolean supports(String taskType);

    Object execute(TaskDefinition taskDefinition, Map<String, Object> context, Map<String, Object> trigger);
}
