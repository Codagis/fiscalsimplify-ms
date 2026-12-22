CREATE TABLE api_client (
	id         uuid         NOT NULL,
	client_id  varchar(100) NOT NULL,
	name       varchar(120) NOT NULL,
	active     boolean      NOT NULL,
	created_at timestamptz  NOT NULL,
	updated_at timestamptz  NOT NULL,
	version    bigint       NOT NULL,
	CONSTRAINT pk_api_client PRIMARY KEY (id),
	CONSTRAINT uq_api_client_client_id UNIQUE (client_id)
);

CREATE TABLE api_client_company (
	api_client_id uuid        NOT NULL,
	company_id    uuid        NOT NULL,
	created_at    timestamptz NOT NULL DEFAULT now(),
	CONSTRAINT pk_api_client_company PRIMARY KEY (api_client_id, company_id),
	CONSTRAINT fk_api_client_company_client FOREIGN KEY (api_client_id) REFERENCES api_client (id),
	CONSTRAINT fk_api_client_company_company FOREIGN KEY (company_id) REFERENCES company (id)
);

CREATE INDEX ix_api_client_company_company ON api_client_company (company_id);

CREATE TABLE admin_user (
	id               uuid         NOT NULL,
	external_subject varchar(100) NOT NULL,
	name             varchar(120) NOT NULL,
	role             varchar(20)  NOT NULL,
	active           boolean      NOT NULL,
	created_at       timestamptz  NOT NULL,
	updated_at       timestamptz  NOT NULL,
	version          bigint       NOT NULL,
	CONSTRAINT pk_admin_user PRIMARY KEY (id),
	CONSTRAINT uq_admin_user_external_subject UNIQUE (external_subject),
	CONSTRAINT ck_admin_user_role CHECK (role IN ('FISCAL_ADMIN', 'FISCAL_ACCOUNTANT'))
);
