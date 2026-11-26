package com.electrolab.dto;

import java.math.BigDecimal;

public record ComponentRequest(String sku, String name, String description, int stock, int minimumStock,
                               BigDecimal unitPrice, String specifications, int categoryId) {
}