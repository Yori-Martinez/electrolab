package com.electrolab.model;

import java.time.LocalDateTime;

public record ProjectMaterial(int projectId, int componentId, String sku, String componentName,
                              int assignedQuantity, String notes, LocalDateTime assignedAt) {
}