package com.company.workflow.infrastructure;

import com.company.workflow.domain.WorkflowInstance;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkflowInstanceRepository extends JpaRepository<WorkflowInstance, UUID> {

    List<WorkflowInstance> findByStatus(String status);
}
