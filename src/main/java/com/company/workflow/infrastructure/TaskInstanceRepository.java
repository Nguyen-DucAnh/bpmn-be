package com.company.workflow.infrastructure;

import com.company.workflow.domain.TaskInstance;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskInstanceRepository extends JpaRepository<TaskInstance, UUID> {

    List<TaskInstance> findByWorkflowInstanceId(UUID workflowInstanceId);
}
