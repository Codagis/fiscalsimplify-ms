-- empresas passa a se chamar company, sem perder dados. As rotas antigas continuam lendo a mesma tabela.
ALTER TABLE empresas RENAME TO company;
ALTER TABLE company RENAME COLUMN razao_social TO legal_name;
ALTER TABLE company RENAME COLUMN nome_fantasia TO trade_name;
ALTER TABLE company RENAME COLUMN inscricao_estadual TO state_registration;
ALTER TABLE company RENAME COLUMN uf TO state;
ALTER TABLE company RENAME COLUMN codigo_municipio TO city_code;
ALTER TABLE company RENAME COLUMN nome_municipio TO city_name;
ALTER TABLE company RENAME COLUMN crt TO tax_regime_code;
ALTER TABLE company RENAME COLUMN criado_em TO created_at;
ALTER TABLE company RENAME COLUMN atualizado_em TO updated_at;

UPDATE company SET updated_at = created_at WHERE updated_at IS NULL;

ALTER TABLE company
	ALTER COLUMN registrada_nuvem SET DEFAULT false,
	ADD COLUMN street                     varchar(60),
	ADD COLUMN street_number              varchar(60),
	ADD COLUMN complement                 varchar(60),
	ADD COLUMN district                   varchar(60),
	ADD COLUMN zip_code                   varchar(8),
	ADD COLUMN phone                      varchar(14),
	ADD COLUMN ibs_cbs_regime_code        varchar(1),
	ADD COLUMN icms_base_includes_ibs_cbs boolean,
	ADD COLUMN active                     boolean NOT NULL DEFAULT true,
	ADD COLUMN version                    bigint  NOT NULL DEFAULT 0,
	ADD CONSTRAINT ck_company_ibs_cbs_regime CHECK (ibs_cbs_regime_code IN ('1', '2', '3', '4'));

ALTER INDEX IF EXISTS idx_empresas_cnpj RENAME TO ix_company_cnpj;
ALTER INDEX IF EXISTS idx_empresas_razao_social RENAME TO ix_company_legal_name;
ALTER INDEX IF EXISTS idx_empresas_nome_fantasia RENAME TO ix_company_trade_name;
ALTER INDEX IF EXISTS idx_empresas_inscricao_estadual RENAME TO ix_company_state_registration;
ALTER INDEX IF EXISTS idx_empresas_uf RENAME TO ix_company_state;
ALTER INDEX IF EXISTS idx_empresas_codigo_municipio RENAME TO ix_company_city_code;
ALTER INDEX IF EXISTS idx_empresas_crt RENAME TO ix_company_tax_regime_code;
ALTER INDEX IF EXISTS idx_empresas_registrada_nuvem RENAME TO ix_company_registrada_nuvem;
ALTER INDEX IF EXISTS idx_empresas_criado_em RENAME TO ix_company_created_at;
ALTER INDEX IF EXISTS idx_empresas_atualizado_em RENAME TO ix_company_updated_at;
