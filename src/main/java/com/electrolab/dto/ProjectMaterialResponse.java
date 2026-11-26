package com.electrolab.dto;

import java.time.LocalDateTime;

public record ProjectMaterialResponse(int componentId, String sku, String componentName, int quantity,
                                      String notes, LocalDateTime assignedAt) {
}