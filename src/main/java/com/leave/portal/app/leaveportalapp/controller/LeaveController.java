package com.leave.portal.app.leaveportalapp.controller;

import com.leave.portal.app.leaveportalapp.model.LeaveRequest;
import com.leave.portal.app.leaveportalapp.model.ManagerDecision;
import lombok.extern.slf4j.Slf4j;
import org.camunda.bpm.engine.RuntimeService;
import org.camunda.bpm.engine.TaskService;
import org.camunda.bpm.engine.task.Task;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/leave")
public class LeaveController {

    @Autowired
    private RuntimeService runtimeService;

    @Autowired
    private TaskService taskService;

    // ============================================
    // Employee submits a leave request
    // This starts the entire Camunda process
    // ============================================
    @PostMapping("/apply")
    public ResponseEntity<Map<String, String>> applyLeave(@RequestBody LeaveRequest request) {

        Map<String, Object> variables = new HashMap<>();
        variables.put("employeeId", request.getEmployeeId());
        variables.put("employeeName", request.getEmployeeName());
        variables.put("employeeEmail", request.getEmployeeEmail());
        variables.put("managerId", request.getManagerId());
        variables.put("managerEmail", request.getManagerEmail());
        variables.put("leaveDays", request.getLeaveDays());
        variables.put("leaveType", request.getLeaveType());       // CASUAL, SICK, ANNUAL
        variables.put("startDate", request.getStartDate());
        variables.put("reason", request.getReason());

        // Start the process — Camunda takes over from here
        // "leave-request" must match the Process ID in your BPMN file
        var instance = runtimeService.startProcessInstanceByKey("leave-request-flow", variables);

        log.info("Leave request has been sent for employeeId={}", request.getEmployeeId());

        return ResponseEntity.ok(Map.of(
            "processInstanceId", instance.getProcessInstanceId(),
            "message", "Leave request submitted successfully"
        ));
    }

    // ============================================
    // Manager sees their pending review tasks
    // React UI calls this to populate the manager's inbox
    // ============================================
    @GetMapping("/tasks/manager/{managerId}")
    public ResponseEntity<List<Map<String, Object>>> getManagerTasks(@PathVariable String managerId) {

        List<Task> tasks = taskService.createTaskQuery()
            .taskAssignee(managerId)
            .processDefinitionKey("leave-request-flow")
            .list();

        List<Map<String, Object>> taskList = tasks.stream()
            .map(task -> {
                // Get process variables to show leave details to the manager
                Map<String, Object> variables = taskService.getVariables(task.getId());

                Map<String, Object> dto = new HashMap<>();
                dto.put("taskId", task.getId());
                dto.put("taskName", task.getName());
                dto.put("employeeName", variables.get("employeeName"));
                dto.put("leaveDays", variables.get("leaveDays"));
                dto.put("leaveType", variables.get("leaveType"));
                dto.put("startDate", variables.get("startDate"));
                dto.put("reason", variables.get("reason"));
                dto.put("leaveBalance", variables.get("leaveBalance"));
                return dto;
            })
            .toList();

        return ResponseEntity.ok(taskList);
    }

    // ============================================
    // Manager approves or rejects the leave
    // This completes the User Task and the process continues
    // ============================================
    @PostMapping("/tasks/{taskId}/decide")
    public ResponseEntity<Map<String, String>> managerDecision(
            @PathVariable String taskId,
            @RequestBody ManagerDecision decision) {

        Map<String, Object> variables = new HashMap<>();
        variables.put("approved", decision.isApproved());
        variables.put("managerComments", decision.getComments());

        // complete() resumes the process
        // → engine moves to "Manager Approved?" XOR gateway
        // → evaluates ${!approved} condition
        // → takes the appropriate path
        taskService.complete(taskId, variables);

        String status = decision.isApproved() ? "approved" : "rejected";
        return ResponseEntity.ok(Map.of("message", "Leave " + status));
    }
}
