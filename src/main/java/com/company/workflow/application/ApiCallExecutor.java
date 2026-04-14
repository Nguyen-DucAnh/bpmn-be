package com.company.workflow.application;

import com.company.workflow.domain.TaskDefinition;
import com.company.workflow.domain.TaskScript;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class ApiCallExecutor implements TaskExecutor {

    public static final String TASK_TYPE = "API_CALL";

    private final ApiCallerService apiCallerService;
    private final ObjectMapper objectMapper;

    public ApiCallExecutor(ApiCallerService apiCallerService, ObjectMapper objectMapper) {
        this.apiCallerService = apiCallerService;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean supports(String taskType) {
        return TASK_TYPE.equalsIgnoreCase(taskType);
    }

    @Override
    public Object execute(TaskDefinition taskDefinition, Map<String, Object> context, Map<String, Object> trigger) {
        Objects.requireNonNull(taskDefinition, "taskDefinition must not be null");
        if (!supports(taskDefinition.getType())) {
            throw new IllegalArgumentException("Unsupported task type for ApiCallExecutor: " + taskDefinition.getType());
        }
        TaskScript taskScript = objectMapper.convertValue(taskDefinition.getScriptJson(), TaskScript.class);
        return apiCallerService.call(taskScript, context, trigger);
    }
}
