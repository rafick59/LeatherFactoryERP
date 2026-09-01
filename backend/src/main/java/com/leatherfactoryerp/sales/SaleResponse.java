package com.leatherfactoryerp.sales;

import java.math.BigDecimal;
import java.time.Instant;
import com.leatherfactoryerp.lots.QualityGrade;

public record SaleResponse(
        String id,
        String lotId,
        String client,
        Instant saleDate,
        String stage,
        QualityGrade quality,
        SaleUnit unit,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal totalAmount
) {
    public static SaleResponse from(Sale sale) {
        return new SaleResponse(
                sale.getId(),
                sale.getLot().getId(),
                sale.getClient() == null ? "-" : sale.getClient().getName(),
                sale.getSaleDate(),
                sale.getStage().name(),
                sale.getQuality(),
                sale.getUnit(),
                sale.getQuantity(),
                sale.getUnitPrice(),
                sale.getTotalAmount()
        );
    }
}