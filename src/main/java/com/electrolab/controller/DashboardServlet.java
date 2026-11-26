package com.electrolab.controller;

import com.electrolab.config.AppContextListener;
import com.electrolab.service.DashboardService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/api/dashboard")
public class DashboardServlet extends ApiServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        handle(request, response, () -> json(response, HttpServletResponse.SC_OK,
                service(AppContextListener.DASHBOARD_SERVICE, DashboardService.class).getDashboard()));
    }
}