package com.leatherfactoryerp.sales;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "clients")
public class Client {
    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String name;

    private String phone;
    private String address;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Client() {
    }

    public Client(String name, String phone, String address) {
        this.id = UUID.randomUUID();
        this.name = name;
        this.phone = phone;
        this.address = address;
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    public String getAddress() {
        return address;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}