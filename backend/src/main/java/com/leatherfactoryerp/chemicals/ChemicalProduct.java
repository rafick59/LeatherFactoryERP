package com.leatherfactoryerp.chemicals;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "chemical_products")
public class ChemicalProduct {
    @Id
    private String id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column(nullable = false)
    private String unit;

    @Column(nullable = false, precision = 14, scale = 3)
    private BigDecimal stock;

    @Column(name = "min_stock", nullable = false, precision = 14, scale = 3)
    private BigDecimal minStock;

    protected ChemicalProduct() {
    }

    public ChemicalProduct(String id, String name, String unit, BigDecimal stock, BigDecimal minStock) {
        this.id = id;
        this.name = name;
        this.unit = unit;
        this.stock = stock;
        this.minStock = minStock;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getUnit() {
        return unit;
    }

    public BigDecimal getStock() {
        return stock;
    }

    public BigDecimal getMinStock() {
        return minStock;
    }

    public void initializeDefaults(java.math.BigDecimal stock, java.math.BigDecimal minStock) {
        this.stock = stock;
        this.minStock = minStock;
    }

    public boolean isLowStock() {
        return stock.compareTo(minStock) <= 0;
    }

    public void addStock(BigDecimal quantity) {
        this.stock = stock.add(quantity);
    }

    public void issue(BigDecimal quantity) {
        if (stock.compareTo(quantity) < 0) {
            throw new IllegalArgumentException("Stock insuffisant pour " + name + ".");
        }
        this.stock = stock.subtract(quantity);
    }
}
