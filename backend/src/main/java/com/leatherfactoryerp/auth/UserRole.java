package com.leatherfactoryerp.auth;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Set;

public enum UserRole {
    /** Direction : accès complet à l'usine et au siège administratif. */
    ADMINISTRATEUR("Administrateur", Set.of(Permission.values())),

    /** Usine : pilote la production et les stocks, sans aucune donnée commerciale ni financière. */
    RESPONSABLE_PRODUCTION("Responsable production", Set.of(
            Permission.DASHBOARD_VIEW,
            Permission.PURCHASES_VIEW,
            Permission.PURCHASES_MANAGE,
            Permission.LOTS_VIEW,
            Permission.LOTS_COMPOSE,
            Permission.PRODUCTION_MANAGE,
            Permission.STOCK_VIEW,
            Permission.STOCK_CHEMICALS_MANAGE)),

    /** Siège administratif : achats, ventes et comptabilité, sans saisie de production. */
    COMPTABLE("Comptable", Set.of(
            Permission.DASHBOARD_VIEW,
            Permission.DASHBOARD_FINANCE,
            Permission.PURCHASES_VIEW,
            Permission.PURCHASES_MANAGE,
            Permission.LOTS_VIEW,
            Permission.STOCK_VIEW,
            Permission.SALES_VIEW,
            Permission.SALES_MANAGE,
            Permission.ACCOUNTING_VIEW,
            Permission.ACCOUNTING_MANAGE));

    private final String label;
    private final Set<Permission> permissions;

    UserRole(String label, Set<Permission> permissions) {
        this.label = label;
        this.permissions = permissions;
    }

    @JsonValue
    public String apiValue() { return name(); }

    public String getLabel() { return label; }

    public Set<Permission> permissions() { return permissions; }

    public boolean can(Permission permission) { return permissions.contains(permission); }

    @JsonCreator
    public static UserRole fromApi(String value) {
        if (value == null) throw new IllegalArgumentException("Rôle obligatoire.");
        return switch (value.trim().toLowerCase()) {
            case "administrateur", "admin" -> ADMINISTRATEUR;
            case "responsable production", "responsable_production", "responsable-production" -> RESPONSABLE_PRODUCTION;
            case "comptable", "comptabilite", "comptabilité" -> COMPTABLE;
            default -> {
                try { yield valueOf(value.trim().toUpperCase()); }
                catch (IllegalArgumentException ex) { throw new IllegalArgumentException("Rôle invalide."); }
            }
        };
    }
}
