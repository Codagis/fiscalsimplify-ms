-- A tributacao e um documento jsonb porque o leiaute muda a cada Nota Tecnica; a chave de busca e relacional.
CREATE TABLE tax_rule (
	id                uuid        NOT NULL,
	company_id        uuid        NOT NULL,
	product_code      varchar(60),
	ncm               varchar(8),
	operation_scope   varchar(12) NOT NULL,
	recipient_type    varchar(14) NOT NULL,
	destination_state varchar(2),
	valid_from        date        NOT NULL,
	valid_to          date,
	definition        jsonb       NOT NULL,
	created_at        timestamptz NOT NULL,
	updated_at        timestamptz NOT NULL,
	version           bigint      NOT NULL,
	CONSTRAINT pk_tax_rule PRIMARY KEY (id),
	CONSTRAINT fk_tax_rule_company FOREIGN KEY (company_id) REFERENCES company (id),
	CONSTRAINT ck_tax_rule_target CHECK ((product_code IS NULL) <> (ncm IS NULL)),
	CONSTRAINT ck_tax_rule_scope CHECK (operation_scope IN ('INTRASTATE', 'INTERSTATE')),
	CONSTRAINT ck_tax_rule_recipient CHECK (recipient_type IN ('TAXPAYER', 'EXEMPT', 'NON_TAXPAYER')),
	CONSTRAINT ck_tax_rule_validity CHECK (valid_to IS NULL OR valid_to >= valid_from)
);

CREATE INDEX ix_tax_rule_product ON tax_rule (company_id, product_code, valid_from);
CREATE INDEX ix_tax_rule_ncm ON tax_rule (company_id, ncm, valid_from);
