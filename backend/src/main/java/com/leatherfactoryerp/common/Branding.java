package com.leatherfactoryerp.common;

/**
 * Identité portée par les documents qui sortent de l'application.
 *
 * <p>Une fiche de production circule dans l'atelier et un dossier de lot accompagne
 * la marchandise : les deux doivent nommer l'entreprise, pas le logiciel. Le nom est
 * défini ici pour que les deux générateurs de PDF ne le retapent pas chacun de leur côté.
 */
public final class Branding {

    /** Raison sociale, en-tête de tout document imprimé. */
    public static final String COMPANY = "Mégisserie North Africa (MNA)";

    /** Nom du logiciel lui-même. */
    public static final String APPLICATION = "LeatherFactory ERP";

    private Branding() {
    }
}
