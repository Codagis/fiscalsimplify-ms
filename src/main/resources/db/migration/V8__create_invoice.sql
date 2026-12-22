CREATE TABLE invoice_number_sequence (
	company_id  uuid        NOT NULL,
	model       varchar(2)  NOT NULL,
	series      integer     NOT NULL,
	environment varchar(12) NOT NULL,
	next_number bigint      NOT NULL,
	CONSTRAINT pk_invoice_number_sequence PRIMARY KEY (company_id, model, series, environment),
	CONSTRAINT fk_invoice_number_sequence_company FOREIGN KEY (company_id) REFERENCES company (id),
	CONSTRAINT ck_invoice_number_sequence_next CHECK (next_number BETWEEN 1 AND 1000000000)
);

CREATE TABLE invoice (
	id                 uuid          NOT NULL,
	company_id         uuid          NOT NULL,
	api_client_id      uuid,
	idempotency_key    varchar(100)  NOT NULL,
	request_hash       varchar(64)   NOT NULL,
	external_reference varchar(100),
	model              varchar(2)    NOT NULL,
	series             integer       NOT NULL,
	number             bigint        NOT NULL,
	environment        varchar(12)   NOT NULL,
	access_key         varchar(44)   NOT NULL,
	status             varchar(12)   NOT NULL,
	number_blocked     boolean       NOT NULL,
	issued_at          timestamptz   NOT NULL,
	recipient_document varchar(14)   NOT NULL,
	recipient_name     varchar(60)   NOT NULL,
	total_amount       numeric(15, 2) NOT NULL,
	status_code        varchar(3),
	status_message     varchar(255),
	protocol           varchar(17),
	authorized_at      timestamptz,
	digest_value       varchar(28)   NOT NULL,
	pending_xml        text,
	storage_pending    boolean       NOT NULL,
	xml_storage_key    varchar(300),
	xml_sha256         varchar(64),
	xml_size           bigint,
	created_at         timestamptz   NOT NULL,
	updated_at         timestamptz   NOT NULL,
	version            bigint        NOT NULL,
	CONSTRAINT pk_invoice PRIMARY KEY (id),
	CONSTRAINT fk_invoice_company FOREIGN KEY (company_id) REFERENCES company (id),
	CONSTRAINT fk_invoice_api_client FOREIGN KEY (api_client_id) REFERENCES api_client (id),
	CONSTRAINT uq_invoice_number UNIQUE (company_id, model, series, number, environment),
	CONSTRAINT uq_invoice_access_key UNIQUE (access_key),
	CONSTRAINT ck_invoice_environment CHECK (environment IN ('PRODUCTION', 'HOMOLOGATION')),
	CONSTRAINT ck_invoice_status CHECK (status IN ('SIGNED', 'PROCESSING', 'AUTHORIZED', 'REJECTED', 'CANCELLED'))
);

CREATE UNIQUE INDEX ux_invoice_idempotency ON invoice (company_id, api_client_id, idempotency_key) NULLS NOT DISTINCT;
CREATE INDEX ix_invoice_company_issued ON invoice (company_id, issued_at);
CREATE INDEX ix_invoice_company_status ON invoice (company_id, status);

CREATE TABLE invoice_item (
	id           uuid           NOT NULL,
	invoice_id   uuid           NOT NULL,
	item_number  integer        NOT NULL,
	product_code varchar(60)    NOT NULL,
	description  varchar(120)   NOT NULL,
	ncm          varchar(8)     NOT NULL,
	cfop         varchar(4)     NOT NULL,
	quantity     numeric(15, 4) NOT NULL,
	unit_price   numeric(21, 10) NOT NULL,
	total_amount numeric(15, 2) NOT NULL,
	taxation     jsonb          NOT NULL,
	CONSTRAINT pk_invoice_item PRIMARY KEY (id),
	CONSTRAINT fk_invoice_item_invoice FOREIGN KEY (invoice_id) REFERENCES invoice (id),
	CONSTRAINT uq_invoice_item_number UNIQUE (invoice_id, item_number)
);
