package com.company.workflow.application;

import com.company.workflow.domain.TaskInstance;
import com.company.workflow.domain.WorkflowInstance;
import com.company.workflow.infrastructure.TaskInstanceRepository;
import com.company.workflow.infrastructure.WorkflowInstanceRepository;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class WorkflowInstanceQueryServiceImpl implements WorkflowInstanceQueryService {

    private final WorkflowInstanceRepository workflowInstanceRepository;
    private final TaskInstanceRepository taskInstanceRepository;

    public WorkflowInstanceQueryServiceImpl(
            WorkflowInstanceRepository workflowInstanceRepository,
            TaskInstanceRepository taskInstanceRepository
    ) {
        this.workflowInstanceRepository = workflowInstanceRepository;
        this.taskInstanceRepository = taskInstanceRepository;
    }

    @Override
    public WorkflowInstance getInstance(UUID workflowInstanceId) {
        return workflowInstanceRepository.findById(workflowInstanceId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "WorkflowInstance not found for id=" + workflowInstanceId));
    }

    @Override
    public List<TaskInstance> getTasks(UUID workflowInstanceId) {
        getInstance(workflowInstanceId);
        return taskInstanceRepository.findByWorkflowInstanceId(workflowInstanceId);
    }
}
