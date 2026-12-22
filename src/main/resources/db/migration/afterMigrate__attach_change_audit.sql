-- Liga a auditoria em toda tabela nova. Historico do Flyway, trilha tecnica e a propria auditoria ficam de fora.
DO $$
DECLARE
	target record;
BEGIN
	FOR target IN
		SELECT cls.relname
		FROM pg_class cls
		JOIN pg_namespace nsp ON nsp.oid = cls.relnamespace
		WHERE nsp.nspname = current_schema()
		  AND cls.relkind = 'r'
		  AND cls.relname IN ('company', 'company_nfe_setting', 'company_certificate', 'api_client', 'api_client_company',
		                      'admin_user', 'tax_rule', 'invoice', 'invoice_item', 'invoice_number_sequence')
		  AND NOT EXISTS (SELECT 1 FROM pg_trigger trg WHERE trg.tgrelid = cls.oid AND trg.tgname = 'tg_audit_change')
	LOOP
		EXECUTE format('CREATE TRIGGER tg_audit_change AFTER INSERT OR UPDATE OR DELETE ON %I FOR EACH ROW EXECUTE FUNCTION audit_register_change()', target.relname);
		EXECUTE format('CREATE TRIGGER tg_audit_truncate AFTER TRUNCATE ON %I FOR EACH STATEMENT EXECUTE FUNCTION audit_register_change()', target.relname);
	END LOOP;
END;
$$;
