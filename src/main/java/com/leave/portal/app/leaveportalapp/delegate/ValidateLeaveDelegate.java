package com.leave.portal.app.leaveportalapp.delegate;

import com.leave.portal.app.leaveportalapp.service.LeaveBalanceService;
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
 *   Delegate Expression: ${validateLeave}
 *   Async Before:        unchecked
 *   Async After:         unchecked
 *
 * What it does:
 *   Reads employeeId and leaveType from process variables
 *   Looks up the employee's leave balance from DB/service
 *   Sets leaveBalance variable → used by the XOR gateway condition
 *
 * Gateway condition on the "No" path:
 *   ${leaveBalance < leaveDays}
 */
@Component("validateLeave")
public class ValidateLeaveDelegate implements JavaDelegate {

    private static final Logger log = LoggerFactory.getLogger(ValidateLeaveDelegate.class);

    @Autowired
    private LeaveBalanceService leaveBalanceService;

    @Override
    public void execute(DelegateExecution execution) throws Exception {

        // READ process variables (set by the REST controller when process started)
        String employeeId = (String) execution.getVariable("employeeId");
        String leaveType = (String) execution.getVariable("leaveType");
        Integer leaveDays = (Integer) execution.getVariable("leaveDays");

        log.info("Validating leave request: employee={}, type={}, days={}",
            employeeId, leaveType, leaveDays);

        // Call your service / repository to get balance
        // This could be a DB query, or an API call to another microservice
        int balance = leaveBalanceService.getBalance(employeeId, leaveType);

        // WRITE process variable — the XOR gateway reads this
        // Gateway condition: ${leaveBalance < leaveDays} → No path (reject)
        // Gateway default flow → Yes path (continue to manager)
        execution.setVariable("leaveBalance", balance);

        log.info("Leave balance for {}: {} days (requested: {})",
            employeeId, balance, leaveDays);
    }
}
