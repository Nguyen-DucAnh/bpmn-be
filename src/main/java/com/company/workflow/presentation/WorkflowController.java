package com.company.workflow.presentation;

import com.company.workflow.application.WorkflowExecutionEngine;
import com.company.workflow.application.WorkflowInstanceQueryService;
import com.company.workflow.domain.WorkflowInstance;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping
public class WorkflowController {

    private final WorkflowExecutionEngine workflowExecutionEngine;
    private final WorkflowInstanceQueryService workflowInstanceQueryService;

    public WorkflowController(
            WorkflowExecutionEngine workflowExecutionEngine,
            WorkflowInstanceQueryService workflowInstanceQueryService
    ) {
        this.workflowExecutionEngine = workflowExecutionEngine;
        this.workflowInstanceQueryService = workflowInstanceQueryService;
    }

    @PostMapping("/workflows/{name}/trigger")
    public WorkflowInstanceResponse triggerWorkflow(
            @PathVariable String name,
            @RequestBody(required = false) TriggerWorkflowRequest request
    ) {
        TriggerWorkflowRequest safeRequest = request == null
                ? new TriggerWorkflowRequest(null, Map.of(), Map.of())
                : request;

        WorkflowInstance workflowInstance = workflowExecutionEngine.startWorkflow(
                name,
                safeRequest.businessKey(),
                safeRequest.context() == null ? Map.of() : safeRequest.context(),
                safeRequest.trigger() == null ? Map.of() : safeRequest.trigger());

        return WorkflowInstanceResponse.from(workflowInstance);
    }

    @GetMapping("/instances/{id}")
    public WorkflowInstanceResponse getInstance(@PathVariable UUID id) {
        return WorkflowInstanceResponse.from(workflowInstanceQueryService.getInstance(id));
    }

    @GetMapping("/instances/{id}/tasks")
    public List<TaskInstanceResponse> getTasks(@PathVariable UUID id) {
        return workflowInstanceQueryService.getTasks(id).stream()
                .map(TaskInstanceResponse::from)
                .toList();
    }
}
