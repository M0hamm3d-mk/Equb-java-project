package com.digitalequb.controller;

public class AdminDashboardController extends BaseDashboardController {

    @Override
    protected String getDashboardHeader() {
        return "Admin Dashboard";
    }

    @Override
    protected boolean isAdminDashboard() {
        return true;
    }
}