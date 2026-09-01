package com.leatherfactoryerp.common;

import org.springframework.boot.flyway.autoconfigure.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FlywayMigrationConfiguration {

    /**
     * Réaligne l'historique Flyway avant de migrer.
     * <p>
     * Les bases installées avant cette version portent des empreintes calculées sur des migrations
     * qui ont depuis été retouchées. Sans réparation, la validation bloque le démarrage et les
     * migrations suivantes ne sont jamais appliquées — c'est ce qui avait conduit à désactiver
     * Flyway sur base existante, laissant le schéma dériver du dépôt.
     * <p>
     * {@code repair} ne modifie que la table d'historique, jamais les données.
     */
    @Bean
    public FlywayMigrationStrategy flywayMigrationStrategy() {
        return flyway -> {
            flyway.repair();
            flyway.migrate();
        };
    }
}
