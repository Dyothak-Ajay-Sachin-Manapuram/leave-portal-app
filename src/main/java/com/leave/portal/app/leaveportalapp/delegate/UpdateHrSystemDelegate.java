package com.leave.portal.app.leaveportalapp.delegate;

import com.leave.portal.app.leaveportalapp.service.HrSystemClient;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * BPMN Config in Modeler:
 *   Task Type:           Service Task
 *   Implementation:      Delegate Expression
 *   Delegate Expression: ${updateHrSystem}
 *   Async Before:        unchecked  (stays in same transaction as manager approval gateway)
 *   Async After:         unchecked  (we originally discussed async after, but since
 *                                    Notify Approved has async before, the wall is already there)
 *
 * What it does:
 *   Calls external HR microservice to:
 *     1. Deduct leave balance
 *     2. Record the approved leave in HR system
 *
 * If this fails:
 *   Exception propagates → transaction rolls back
 *   → Manager approval task reappears (not yet committed)
 *   → Manager can retry
 *
 * This is the CRITICAL write — must succeed before process can continue.
 */
@Component("updateHrSystem")
public class UpdateHrSystemDelegate implements JavaDelegate {

    private static final Logger log = LoggerFactory.getLogger(UpdateHrSystemDelegate.class);

    @Autowired
    private HrSystemClient hrSystemClient;

    @Override
    public void execute(DelegateExecution execution) throws Exception {

        String employeeId = (String) execution.getVariable("employeeId");
        Integer leaveDays = (Integer) execution.getVariable("leaveDays");
        String leaveType = (String) execution.getVariable("leaveType");
        String startDate = (String) execution.getVariable("startDate");
        String managerId = (String) execution.getVariable("managerId");

        log.info("Updating HR system: employee={}, days={}, type={}, start={}",
            employeeId, leaveDays, leaveType, startDate);

        // Call external HR microservice
        // If this throws → transaction rolls back → manager's approval is undone
        // This is correct — we don't want half-committed state
        hrSystemClient.deductLeaveBalance(employeeId, leaveType, leaveDays);
        hrSystemClient.recordLeave(employeeId, leaveType, leaveDays, startDate, managerId);

        execution.setVariable("hrUpdated", true);
        execution.setVariable("hrUpdateTimestamp", System.currentTimeMillis());

        log.info("HR system updated successfully for employee={}", employeeId);
    }
}
