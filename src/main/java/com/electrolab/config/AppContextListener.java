package com.electrolab.config;

import com.electrolab.dao.CategoryDao;
import com.electrolab.dao.ComponentDao;
import com.electrolab.dao.ProjectDao;
import com.electrolab.dao.jdbc.JdbcCategoryDao;
import com.electrolab.dao.jdbc.JdbcComponentDao;
import com.electrolab.dao.jdbc.JdbcProjectDao;
import com.electrolab.service.CategoryService;
import com.electrolab.service.ComponentService;
import com.electrolab.service.DashboardService;
import com.electrolab.service.ProjectService;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class AppContextListener implements ServletContextListener {
    public static final String CATEGORY_SERVICE = "categoryService";
    public static final String COMPONENT_SERVICE = "componentService";
    public static final String PROJECT_SERVICE = "projectService";
    public static final String DASHBOARD_SERVICE = "dashboardService";

    private HikariDataSource dataSource;

    @Override
    public void contextInitialized(ServletContextEvent event) {
        dataSource = DatabaseConfig.createDataSource();
        CategoryDao categoryDao = new JdbcCategoryDao(dataSource);
        ComponentDao componentDao = new JdbcComponentDao(dataSource);
        ProjectDao projectDao = new JdbcProjectDao(dataSource);
        event.getServletContext().setAttribute(CATEGORY_SERVICE, new CategoryService(categoryDao));
        event.getServletContext().setAttribute(COMPONENT_SERVICE, new ComponentService(componentDao, categoryDao));
        event.getServletContext().setAttribute(PROJECT_SERVICE,
                new ProjectService(projectDao, componentDao, dataSource));
        event.getServletContext().setAttribute(DASHBOARD_SERVICE,
                new DashboardService(componentDao, projectDao));
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        if (dataSource != null) {
            dataSource.close();
        }
    }
}