package com.leatherfactoryerp.lots;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;
import com.leatherfactoryerp.sales.SaleUnit;

@Entity
@Table(name = "lot_quality_balances")
public class LotQualityBalance {
    @Id @GeneratedValue private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "lot_id", nullable = false) private Lot lot;
    @Enumerated(EnumType.STRING) @Column(name = "stage", nullable = false) private ProductStage stage;
    @Enumerated(EnumType.STRING) @Column(name = "product_type", nullable = false) private ProductType productType;
    @Enumerated(EnumType.STRING) @Column(name = "quality", nullable = false, length = 10) private QualityGrade quality;
    @Column(nullable = false) private int pieces;
    @Column(nullable = false, precision = 14, scale = 3) private BigDecimal kilograms;
    @Column(name = "square_feet", nullable = false, precision = 14, scale = 3) private BigDecimal squareFeet;

    protected LotQualityBalance() {}

    public LotQualityBalance(Lot lot, ProductStage stage, ProductType productType, QualityGrade quality,
                             int pieces, BigDecimal kilograms, BigDecimal squareFeet) {
        this.lot = lot; this.stage = stage; this.productType = productType; this.quality = quality;
        this.pieces = pieces; this.kilograms = kilograms; this.squareFeet = squareFeet;
    }
    public UUID getId(){return id;} 
    public Lot getLot(){return lot;} 
    public ProductStage getStage(){return stage;}
    public ProductType getProductType(){return productType;} 
    public QualityGrade getQuality(){return quality;}
    public int getPieces(){return pieces;} 
    public BigDecimal getKilograms(){return kilograms;} 
    public BigDecimal getSquareFeet(){return squareFeet;}
    public void moveTo(ProductStage newStage, ProductType newType){
        this.stage = newStage;
        this.productType = newType;
    }

    /** La surface évolue à chaque étape du travail humide : elle est redéclarée en sortie. */
    public void updateSquareFeet(BigDecimal newSquareFeet){
        if (newSquareFeet == null || newSquareFeet.signum() <= 0) {
            throw new IllegalArgumentException(
                    "La surface de sortie est obligatoire pour la qualité " + quality.name() + ".");
        }
        this.squareFeet = newSquareFeet;
    }
    public void sell(BigDecimal quantity, SaleUnit unit){
        switch(unit){
            case PIECE -> { int q=quantity.intValueExact(); if(q>pieces) throw new IllegalArgumentException("Stock insuffisant."); pieces-=q; }
            case KG -> { if(quantity.compareTo(kilograms)>0) throw new IllegalArgumentException("Stock insuffisant."); kilograms=kilograms.subtract(quantity); }
            case PIED_CARRE -> { if(quantity.compareTo(squareFeet)>0) throw new IllegalArgumentException("Stock insuffisant."); squareFeet=squareFeet.subtract(quantity); }
            default -> throw new IllegalArgumentException("Unité de vente invalide.");
        }
    }
    public boolean empty(){ return pieces==0 && kilograms.signum()==0 && squareFeet.signum()==0; }
}
