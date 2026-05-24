package com.digitalequb.controller;

public class MemberDashboardController extends BaseDashboardController {

    @Override
    protected String getDashboardHeader() {
        return "Member Dashboard";
    }

    @Override
    protected boolean isAdminDashboard() {
        return false;
    }
}