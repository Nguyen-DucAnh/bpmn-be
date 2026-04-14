package com.company.workflow;

import com.company.workflow.infrastructure.ExecutionContextRepository;
import com.company.workflow.infrastructure.TaskDefinitionRepository;
import com.company.workflow.infrastructure.TaskInstanceRepository;
import com.company.workflow.infrastructure.WorkflowDefinitionRepository;
import com.company.workflow.infrastructure.WorkflowInstanceRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration," +
                "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration"
})
class BpmnBackendApplicationTests {

    @MockitoBean
    private ExecutionContextRepository executionContextRepository;

    @MockitoBean
    private WorkflowDefinitionRepository workflowDefinitionRepository;

    @MockitoBean
    private WorkflowInstanceRepository workflowInstanceRepository;

    @MockitoBean
    private TaskDefinitionRepository taskDefinitionRepository;

    @MockitoBean
    private TaskInstanceRepository taskInstanceRepository;

    @MockitoBean
    private EntityManager entityManager;

    @Test
    void contextLoads() {
    }
}
