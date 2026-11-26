package com.electrolab.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record Project(int id, String code, String name, String description, String owner, String status,
                      LocalDate startDate, LocalDate estimatedEndDate, LocalDateTime createdAt) {
}