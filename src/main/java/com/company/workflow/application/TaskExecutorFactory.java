package com.company.workflow.application;

import com.company.workflow.domain.TaskDefinition;
import java.util.List;
import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class TaskExecutorFactory {

    private final List<TaskExecutor> taskExecutors;

    public TaskExecutorFactory(List<TaskExecutor> taskExecutors) {
        this.taskExecutors = List.copyOf(taskExecutors);
    }

    public TaskExecutor getExecutor(TaskDefinition taskDefinition) {
        Objects.requireNonNull(taskDefinition, "taskDefinition must not be null");
        return getExecutor(taskDefinition.getType());
    }

    public TaskExecutor getExecutor(String taskType) {
        return taskExecutors.stream()
                .filter(executor -> executor.supports(taskType))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No TaskExecutor found for taskType=" + taskType));
    }
}
