package com.moneymate.currency.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "currencies")
public class Currency {

    @Id
    @Column(length = 3)
    private String code;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false, length = 8)
    private String symbol;

    @Column(name = "decimal_places", nullable = false)
    private short decimalPlaces;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    public String getCode() { return code; }
    public String getName() { return name; }
    public String getSymbol() { return symbol; }
    public short getDecimalPlaces() { return decimalPlaces; }
    public boolean isActive() { return active; }
}
