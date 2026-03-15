package com.leave.portal.app.leaveportalapp.model;

public class ManagerDecision {
    private boolean approved;
    private String comments;

    public boolean isApproved() { return approved; }
    public void setApproved(boolean approved) { this.approved = approved; }
    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }
}
