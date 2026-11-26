package com.electrolab.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record ProjectResponse(int id, String code, String name, String description, String owner, String status,
                              LocalDate startDate, LocalDate estimatedEndDate, LocalDateTime createdAt,
                              List<ProjectMaterialResponse> components) {
}