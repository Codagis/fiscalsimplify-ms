CREATE TABLE audit_change_log (
	id          bigint GENERATED ALWAYS AS IDENTITY,
	table_name  varchar(63) NOT NULL,
	operation   varchar(8)  NOT NULL,
	actor       varchar(200),
	request_id  varchar(64),
	before_data jsonb,
	after_data  jsonb,
	created_at  timestamptz NOT NULL DEFAULT now(),
	CONSTRAINT pk_audit_change_log PRIMARY KEY (id),
	CONSTRAINT ck_audit_change_log_operation CHECK (operation IN ('INSERT', 'UPDATE', 'DELETE', 'TRUNCATE'))
);

CREATE INDEX ix_audit_change_log_table_created ON audit_change_log (table_name, created_at);

-- Material sigiloso e XML nunca entram no registro de auditoria.
CREATE FUNCTION audit_masked(data jsonb) RETURNS jsonb LANGUAGE sql IMMUTABLE AS $$
	SELECT data - ARRAY['encrypted_password', 'wrapped_data_key', 'pending_xml', 'recipient_document', 'recipient_name'];
$$;

CREATE FUNCTION audit_register_change() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
	INSERT INTO audit_change_log (table_name, operation, actor, request_id, before_data, after_data)
	VALUES (
		TG_TABLE_NAME,
		TG_OP,
		nullif(current_setting('fiscalsimplify.actor', true), ''),
		nullif(current_setting('fiscalsimplify.request_id', true), ''),
		CASE WHEN TG_OP IN ('UPDATE', 'DELETE') THEN audit_masked(to_jsonb(OLD)) END,
		CASE WHEN TG_OP IN ('INSERT', 'UPDATE') THEN audit_masked(to_jsonb(NEW)) END
	);
	RETURN NULL;
END;
$$;

CREATE FUNCTION audit_reject_change() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
	RAISE EXCEPTION 'audit_change_log e imutavel';
END;
$$;

CREATE TRIGGER tg_audit_change_log_immutable
	BEFORE UPDATE OR DELETE OR TRUNCATE ON audit_change_log
	FOR EACH STATEMENT EXECUTE FUNCTION audit_reject_change();
