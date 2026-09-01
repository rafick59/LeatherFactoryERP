-- Initialisation de l'environnement PostgreSQL.
-- Le schéma applicatif est exclusivement géré par Flyway dans Spring Boot.
-- Exécuter ensuite l'application : Flyway applique toutes les migrations à chaque démarrage.
\set ON_ERROR_STOP on

SELECT 'CREATE ROLE leather_admin LOGIN PASSWORD ''leather_admin'''
WHERE NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'leather_admin')\gexec

SELECT 'CREATE DATABASE leather_factory OWNER leather_admin'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'leather_factory')\gexec

\connect leather_factory

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- Ne pas créer de tables ici : backend/src/main/resources/db/migration est la source de vérité.
