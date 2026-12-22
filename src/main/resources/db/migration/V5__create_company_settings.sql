CREATE TABLE company_nfe_setting (
	id             uuid        NOT NULL,
	company_id     uuid        NOT NULL,
	default_series integer     NOT NULL,
	environment    varchar(12) NOT NULL,
	created_at     timestamptz NOT NULL,
	updated_at     timestamptz NOT NULL,
	version        bigint      NOT NULL,
	CONSTRAINT pk_company_nfe_setting PRIMARY KEY (id),
	CONSTRAINT uq_company_nfe_setting_company UNIQUE (company_id),
	CONSTRAINT fk_company_nfe_setting_company FOREIGN KEY (company_id) REFERENCES company (id),
	CONSTRAINT ck_company_nfe_setting_series CHECK (default_series BETWEEN 0 AND 889),
	CONSTRAINT ck_company_nfe_setting_environment CHECK (environment IN ('PRODUCTION', 'HOMOLOGATION'))
);

CREATE TABLE company_certificate (
	id                 uuid         NOT NULL,
	company_id         uuid         NOT NULL,
	storage_key        varchar(300) NOT NULL,
	wrapped_data_key   varchar(200) NOT NULL,
	encrypted_password varchar(400) NOT NULL,
	master_key_id      varchar(16)  NOT NULL,
	subject            varchar(500) NOT NULL,
	document           varchar(14)  NOT NULL,
	not_before         timestamptz  NOT NULL,
	not_after          timestamptz  NOT NULL,
	thumbprint_sha256  varchar(64)  NOT NULL,
	status             varchar(10)  NOT NULL,
	created_at         timestamptz  NOT NULL,
	updated_at         timestamptz  NOT NULL,
	version            bigint       NOT NULL,
	CONSTRAINT pk_company_certificate PRIMARY KEY (id),
	CONSTRAINT fk_company_certificate_company FOREIGN KEY (company_id) REFERENCES company (id),
	CONSTRAINT ck_company_certificate_status CHECK (status IN ('ACTIVE', 'REPLACED'))
);

CREATE UNIQUE INDEX ux_company_certificate_active ON company_certificate (company_id) WHERE status = 'ACTIVE';
CREATE INDEX ix_company_certificate_not_after ON company_certificate (not_after);
