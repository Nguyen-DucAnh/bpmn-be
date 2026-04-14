package com.company.workflow.presentation;

import com.company.workflow.domain.TaskInstance;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record TaskInstanceResponse(
        UUID id,
        UUID workflowInstanceId,
        UUID taskDefinitionId,
        String status,
        String assignee,
        Map<String, Object> context,
        Instant startedAt,
        Instant updatedAt
) {
    public static TaskInstanceResponse from(TaskInstance taskInstance) {
        return new TaskInstanceResponse(
                taskInstance.getId(),
                taskInstance.getWorkflowInstance() == null ? null : taskInstance.getWorkflowInstance().getId(),
                taskInstance.getTaskDefinition() == null ? null : taskInstance.getTaskDefinition().getId(),
                taskInstance.getStatus(),
                taskInstance.getAssignee(),
                taskInstance.getContext(),
                taskInstance.getStartedAt(),
                taskInstance.getUpdatedAt());
    }
}
