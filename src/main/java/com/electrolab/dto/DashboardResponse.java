package com.electrolab.dto;

import java.util.List;

public record DashboardResponse(int componentCount, int lowStockCount, int projectCount, int activeProjectCount,
                                List<ComponentResponse> lowStockComponents, List<ProjectResponse> recentProjects) {
}