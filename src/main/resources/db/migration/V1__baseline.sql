-- Reproduz o esquema que o Hibernate mantinha. Em bancos que ja existem, o Flyway apenas marca esta versao.
CREATE TABLE empresas (
	id                 uuid                        NOT NULL,
	cnpj               varchar(14)                 NOT NULL,
	razao_social       varchar(200)                NOT NULL,
	nome_fantasia      varchar(200),
	inscricao_estadual varchar(14),
	uf                 varchar(2),
	codigo_municipio   varchar(7),
	nome_municipio     varchar(100),
	crt                integer,
	registrada_nuvem   boolean                     NOT NULL,
	criado_em          timestamp(6) with time zone NOT NULL,
	atualizado_em      timestamp(6) with time zone,
	CONSTRAINT empresas_pkey PRIMARY KEY (id),
	CONSTRAINT empresas_cnpj_key UNIQUE (cnpj)
);

CREATE INDEX idx_empresas_cnpj ON empresas (cnpj);
CREATE INDEX idx_empresas_razao_social ON empresas (razao_social);
CREATE INDEX idx_empresas_nome_fantasia ON empresas (nome_fantasia);
CREATE INDEX idx_empresas_inscricao_estadual ON empresas (inscricao_estadual);
CREATE INDEX idx_empresas_uf ON empresas (uf);
CREATE INDEX idx_empresas_codigo_municipio ON empresas (codigo_municipio);
CREATE INDEX idx_empresas_crt ON empresas (crt);
CREATE INDEX idx_empresas_registrada_nuvem ON empresas (registrada_nuvem);
CREATE INDEX idx_empresas_criado_em ON empresas (criado_em);
CREATE INDEX idx_empresas_atualizado_em ON empresas (atualizado_em);
