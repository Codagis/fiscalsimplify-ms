#!/bin/bash
# Roda uma unica vez, na criacao do volume: separa o banco da API e o do Keycloak, cada um com seu usuario.
set -e

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres <<'SQL'
\getenv api_role DB_USERNAME
\getenv api_password DB_PASSWORD
\getenv api_database DB_DATABASE
\getenv keycloak_password KEYCLOAK_DB_PASSWORD

SELECT format('CREATE ROLE %I LOGIN', :'api_role')
WHERE NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = :'api_role') \gexec
SELECT format('ALTER ROLE %I PASSWORD %L', :'api_role', :'api_password') \gexec
SELECT format('CREATE DATABASE %I OWNER %I', :'api_database', :'api_role')
WHERE NOT EXISTS (SELECT 1 FROM pg_database WHERE datname = :'api_database') \gexec
SELECT format('REVOKE CONNECT ON DATABASE %I FROM PUBLIC', :'api_database') \gexec

CREATE ROLE keycloak LOGIN;
SELECT format('ALTER ROLE keycloak PASSWORD %L', :'keycloak_password') \gexec
CREATE DATABASE keycloak OWNER keycloak;
REVOKE CONNECT ON DATABASE keycloak FROM PUBLIC;
SQL
