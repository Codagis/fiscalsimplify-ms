-- Acesso a tela de cadastro: link de uso unico trocado por uma sessao curta. So os resumos SHA-256 sao guardados.
CREATE TABLE panel_access (
	id                 uuid        NOT NULL,
	admin_user_id      uuid        NOT NULL,
	link_hash          varchar(64) NOT NULL,
	link_expires_at    timestamptz NOT NULL,
	redeemed_at        timestamptz,
	session_hash       varchar(64),
	session_expires_at timestamptz,
	revoked_at         timestamptz,
	created_at         timestamptz NOT NULL,
	updated_at         timestamptz NOT NULL,
	version            bigint      NOT NULL,
	CONSTRAINT pk_panel_access PRIMARY KEY (id),
	CONSTRAINT uq_panel_access_link_hash UNIQUE (link_hash),
	CONSTRAINT uq_panel_access_session_hash UNIQUE (session_hash),
	CONSTRAINT fk_panel_access_admin_user FOREIGN KEY (admin_user_id) REFERENCES admin_user (id),
	CONSTRAINT ck_panel_access_session CHECK ((redeemed_at IS NULL) = (session_hash IS NULL) AND (session_hash IS NULL) = (session_expires_at IS NULL))
);

CREATE INDEX ix_panel_access_admin_user ON panel_access (admin_user_id);
