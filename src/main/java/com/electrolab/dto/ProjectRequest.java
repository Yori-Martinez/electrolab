package com.electrolab.dto;

import java.time.LocalDate;

public record ProjectRequest(String code, String name, String description, String owner, String status,
                             LocalDate startDate, LocalDate estimatedEndDate) {
}