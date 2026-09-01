package com.leatherfactoryerp.auth;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "app_users")
public class AppUser {
    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String username;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(name = "role_id", nullable = false)
    private UserRole role;

    @Column(nullable = false)
    private String cin;

    @Column(nullable = false)
    private String adresse;

    @Column(nullable = false)
    private String telephone;

    @Column(nullable = false)
    private boolean actif;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected AppUser() {
    }

    public AppUser(String username, String passwordHash, String fullName, UserRole role, String cin, String adresse, String telephone, boolean actif) {
        this.id = UUID.randomUUID();
        this.username = username;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.cin = cin;
        this.adresse = adresse;
        this.telephone = telephone;
        this.actif = actif;
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public UserRole getRole() {
        return role;
    }

    public String getCin() {
        return cin;
    }

    public String getAdresse() {
        return adresse;
    }

    public String getTelephone() {
        return telephone;
    }

    public boolean isActif() {
        return actif;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void updateDetails(String adresse, String telephone, UserRole role, boolean actif) {
        this.adresse = adresse;
        this.telephone = telephone;
        this.role = role;
        this.actif = actif;
    }

    public void updateProfile(String adresse, String telephone) {
        this.adresse = adresse;
        this.telephone = telephone;
    }

    public void setActive(boolean actif) {
        this.actif = actif;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }
}
