package com.leave.portal.app.leaveportalapp.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Client for external HR microservice.
 * In production: Feign client or RestTemplate calling the HR API.
 * For local testing: logs and returns success.
 */
@Service
public class HrSystemClient {

    private static final Logger log = LoggerFactory.getLogger(HrSystemClient.class);

    public void deductLeaveBalance(String employeeId, String leaveType, int days) {
        // In production: call HR microservice API
        // PUT /api/hr/balance/{employeeId}?type={leaveType}&deduct={days}
        log.info("HR API: Deducting {} {} days for employee {}", days, leaveType, employeeId);
    }

    public void recordLeave(String employeeId, String leaveType, int days,
                            String startDate, String approvedBy) {
        // In production: call HR microservice API
        // POST /api/hr/leaves
        log.info("HR API: Recording leave - employee={}, type={}, days={}, start={}, approver={}",
            employeeId, leaveType, days, startDate, approvedBy);
    }
}
