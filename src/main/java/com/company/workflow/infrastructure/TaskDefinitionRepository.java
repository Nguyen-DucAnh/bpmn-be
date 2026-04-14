package com.company.workflow.infrastructure;

import com.company.workflow.domain.TaskDefinition;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskDefinitionRepository extends JpaRepository<TaskDefinition, UUID> {

    List<TaskDefinition> findByWorkflowDefinitionIdOrderByStepOrderAsc(UUID workflowDefinitionId);
}
