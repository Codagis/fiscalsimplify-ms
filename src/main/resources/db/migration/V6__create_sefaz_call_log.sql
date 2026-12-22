-- Trilha tecnica das chamadas: sem XML, sem dados do destinatario.
CREATE TABLE sefaz_call_log (
	id              bigint GENERATED ALWAYS AS IDENTITY,
	company_id      uuid        NOT NULL,
	service         varchar(20) NOT NULL,
	state           varchar(2)  NOT NULL,
	environment     varchar(12) NOT NULL,
	access_key      varchar(44),
	status_code     varchar(3),
	succeeded       boolean     NOT NULL,
	duration_millis bigint      NOT NULL,
	created_at      timestamptz NOT NULL DEFAULT now(),
	CONSTRAINT pk_sefaz_call_log PRIMARY KEY (id),
	CONSTRAINT fk_sefaz_call_log_company FOREIGN KEY (company_id) REFERENCES company (id)
);

CREATE INDEX ix_sefaz_call_log_company_created ON sefaz_call_log (company_id, created_at);
