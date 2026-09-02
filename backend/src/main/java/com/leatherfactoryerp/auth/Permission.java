package com.leatherfactoryerp.auth;

/**
 * Droit fonctionnel élémentaire. Les règles HTTP et la navigation React sont dérivées
 * de cette énumération, de sorte qu'un seul endroit décrit ce qu'un rôle peut faire.
 */
public enum Permission {
    DASHBOARD_VIEW,
    DASHBOARD_FINANCE,
    PURCHASES_VIEW,
    PURCHASES_MANAGE,
    LOTS_VIEW,
    LOTS_COMPOSE,
    PRODUCTION_MANAGE,
    STOCK_VIEW,
    STOCK_CHEMICALS_MANAGE,
    SALES_VIEW,
    SALES_MANAGE,
    ACCOUNTING_VIEW,
    ACCOUNTING_MANAGE,
    USERS_MANAGE;

    public String authority() {
        return "PERM_" + name();
    }
}
