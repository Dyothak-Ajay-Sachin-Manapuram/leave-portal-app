package com.leave.portal.app.leaveportalapp.delegate;

import com.leave.portal.app.leaveportalapp.service.EmailService;
import org.camunda.bpm.engine.delegate.DelegateExecution;
import org.camunda.bpm.engine.delegate.JavaDelegate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * BPMN Config in Modeler (used for ALL 3 Send Tasks):
 *   Task Type:           Send Task
 *   Implementation:      Delegate Expression
 *   Delegate Expression: ${notifyEmployee}
 *
 *   Used by:
 *     - "Notify Rejected" (balance insufficient)
 *     - "Rejected by manager"
 *     - "Notify Approved"
 *
 * How it knows which notification to send:
 *   It reads the current activity name from the execution context.
 *   No need for separate delegates for each Send Task.
 *
 * Exception handling:
 *   SWALLOWS exceptions — logs and continues.
 *   Notification failure should never block the process.
 */
@Component("notifyEmployee")
public class NotifyEmployeeDelegate implements JavaDelegate {

    private static final Logger log = LoggerFactory.getLogger(NotifyEmployeeDelegate.class);

    @Autowired
    private EmailService emailService;

    @Override
    public void execute(DelegateExecution execution) throws Exception {

        String employeeEmail = (String) execution.getVariable("employeeEmail");
        String employeeName = (String) execution.getVariable("employeeName");
        String activityName = execution.getCurrentActivityName(); // "Notify Rejected", "Notify Approved", etc.

        try {
            String subject;
            String body;

            // Determine which notification based on where we are in the process
            if (activityName.toLowerCase().contains("rejected")) {

                String reason = determineRejectionReason(execution);
                subject = "Leave Request - Rejected";
                body = String.format(
                    "Hi %s,\n\nYour leave request has been rejected.\nReason: %s\n\nRegards,\nHR System",
                    employeeName, reason
                );

            } else if (activityName.toLowerCase().contains("approved")) {

                Integer leaveDays = (Integer) execution.getVariable("leaveDays");
                String startDate = (String) execution.getVariable("startDate");
                subject = "Leave Request - Approved";
                body = String.format(
                    "Hi %s,\n\nYour leave request for %d days starting %s has been approved.\n\nRegards,\nHR System",
                    employeeName, leaveDays, startDate
                );

            } else {
                subject = "Leave Request Update";
                body = String.format("Hi %s,\n\nYour leave request has been updated.\n\nRegards,\nHR System",
                    employeeName);
            }

            emailService.sendEmail(employeeEmail, subject, body);
            log.info("Notification sent to {} for activity: {}", employeeEmail, activityName);

        } catch (Exception e) {
            // SWALLOW the exception — notification failure should not block the process
            // The process continues to the End Event regardless
            log.error("Failed to send notification to {} for activity: {}",
                employeeEmail, activityName, e);
            // Do NOT rethrow — this is intentional
        }
    }

    private String determineRejectionReason(DelegateExecution execution) {
        // Check if manager rejected or balance was insufficient
        Object approved = execution.getVariable("approved");
        if (approved != null && !(Boolean) approved) {
            String comments = (String) execution.getVariable("managerComments");
            return "Manager rejected" + (comments != null ? ": " + comments : "");
        }

        Integer balance = (Integer) execution.getVariable("leaveBalance");
        Integer requested = (Integer) execution.getVariable("leaveDays");
        return String.format("Insufficient leave balance (%d available, %d requested)", balance, requested);
    }
}
