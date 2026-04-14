package com.company.workflow.infrastructure;

import com.company.workflow.domain.ExecutionContext;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExecutionContextRepository extends JpaRepository<ExecutionContext, UUID> {

    Optional<ExecutionContext> findByWorkflowInstanceId(UUID workflowInstanceId);
}
