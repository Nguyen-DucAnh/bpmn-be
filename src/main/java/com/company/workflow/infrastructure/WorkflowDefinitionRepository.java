package com.company.workflow.infrastructure;

import com.company.workflow.domain.WorkflowDefinition;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkflowDefinitionRepository extends JpaRepository<WorkflowDefinition, UUID> {

    Optional<WorkflowDefinition> findByWorkflowKey(String workflowKey);
}
