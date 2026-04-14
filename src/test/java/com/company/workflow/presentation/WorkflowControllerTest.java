package com.company.workflow.presentation;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.company.workflow.application.WorkflowExecutionEngine;
import com.company.workflow.application.WorkflowInstanceQueryService;
import com.company.workflow.domain.TaskDefinition;
import com.company.workflow.domain.TaskInstance;
import com.company.workflow.domain.WorkflowDefinition;
import com.company.workflow.domain.WorkflowInstance;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = WorkflowController.class)
class WorkflowControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private WorkflowExecutionEngine workflowExecutionEngine;

    @MockitoBean
    private WorkflowInstanceQueryService workflowInstanceQueryService;

    @Test
    void triggersWorkflow() throws Exception {
        UUID workflowDefinitionId = UUID.randomUUID();
        UUID workflowInstanceId = UUID.randomUUID();
        WorkflowInstance workflowInstance = WorkflowInstance.builder()
                .id(workflowInstanceId)
                .workflowDefinition(WorkflowDefinition.builder().id(workflowDefinitionId).build())
                .businessKey("BK-1")
                .status("COMPLETED")
                .context(Map.of("result", "ok"))
                .build();

        when(workflowExecutionEngine.startWorkflow(
                "order-flow",
                "BK-1",
                Map.of("orderId", "ORD-1"),
                Map.of("source", "web")))
                .thenReturn(workflowInstance);

        mockMvc.perform(post("/workflows/order-flow/trigger")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsBytes(new TriggerWorkflowRequest(
                                "BK-1",
                                Map.of("orderId", "ORD-1"),
                                Map.of("source", "web")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(workflowInstanceId.toString()))
                .andExpect(jsonPath("$.workflowDefinitionId").value(workflowDefinitionId.toString()))
                .andExpect(jsonPath("$.businessKey").value("BK-1"))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.context.result").value("ok"));
    }

    @Test
    void getsWorkflowInstance() throws Exception {
        UUID workflowDefinitionId = UUID.randomUUID();
        UUID workflowInstanceId = UUID.randomUUID();
        WorkflowInstance workflowInstance = WorkflowInstance.builder()
                .id(workflowInstanceId)
                .workflowDefinition(WorkflowDefinition.builder().id(workflowDefinitionId).build())
                .businessKey("BK-2")
                .status("RUNNING")
                .context(Map.of("step", "apiCall"))
                .build();

        when(workflowInstanceQueryService.getInstance(workflowInstanceId)).thenReturn(workflowInstance);

        mockMvc.perform(get("/instances/{id}", workflowInstanceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(workflowInstanceId.toString()))
                .andExpect(jsonPath("$.status").value("RUNNING"))
                .andExpect(jsonPath("$.context.step").value("apiCall"));
    }

    @Test
    void getsWorkflowTasks() throws Exception {
        UUID workflowInstanceId = UUID.randomUUID();
        UUID taskDefinitionId = UUID.randomUUID();
        UUID taskInstanceId = UUID.randomUUID();
        TaskInstance taskInstance = TaskInstance.builder()
                .id(taskInstanceId)
                .workflowInstance(WorkflowInstance.builder().id(workflowInstanceId).build())
                .taskDefinition(TaskDefinition.builder().id(taskDefinitionId).build())
                .status("COMPLETED")
                .assignee("system")
                .context(Map.of("result", "ok"))
                .build();

        when(workflowInstanceQueryService.getTasks(workflowInstanceId)).thenReturn(List.of(taskInstance));

        mockMvc.perform(get("/instances/{id}/tasks", workflowInstanceId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(taskInstanceId.toString()))
                .andExpect(jsonPath("$[0].workflowInstanceId").value(workflowInstanceId.toString()))
                .andExpect(jsonPath("$[0].taskDefinitionId").value(taskDefinitionId.toString()))
                .andExpect(jsonPath("$[0].status").value("COMPLETED"))
                .andExpect(jsonPath("$[0].context.result").value("ok"));
    }

    @Test
    void returnsNotFoundWhenInstanceMissing() throws Exception {
        UUID workflowInstanceId = UUID.randomUUID();
        when(workflowInstanceQueryService.getInstance(workflowInstanceId))
                .thenThrow(new EntityNotFoundException("WorkflowInstance not found for id=" + workflowInstanceId));

        mockMvc.perform(get("/instances/{id}", workflowInstanceId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("WorkflowInstance not found for id=" + workflowInstanceId));
    }
}
