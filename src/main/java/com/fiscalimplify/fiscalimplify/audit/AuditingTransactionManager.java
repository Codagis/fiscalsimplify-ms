package com.fiscalimplify.fiscalimplify.audit;

import com.fiscalimplify.fiscalimplify.commons.web.RequestIdFilter;
import jakarta.persistence.EntityManagerFactory;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Optional;
import org.slf4j.MDC;
import org.springframework.jdbc.datasource.ConnectionHolder;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Informa ao banco, no início de cada transação, quem age e qual é a requisição. Os gatilhos de auditoria leem
 * esses valores.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public class AuditingTransactionManager extends JpaTransactionManager {

	private static final String CONTEXT_SQL =
			"SELECT set_config('fiscalsimplify.actor', ?, true), set_config('fiscalsimplify.request_id', ?, true)";

	public AuditingTransactionManager(EntityManagerFactory entityManagerFactory) {
		super(entityManagerFactory);
	}

	@Override
	protected void doBegin(Object transaction, TransactionDefinition definition) {
		super.doBegin(transaction, definition);
		if (TransactionSynchronizationManager.getResource(getDataSource()) instanceof ConnectionHolder holder) {
			registerContext(holder.getConnection());
		}
	}

	private void registerContext(Connection connection) {
		try (PreparedStatement statement = connection.prepareStatement(CONTEXT_SQL)) {
			statement.setString(1, currentActor());
			statement.setString(2, Optional.ofNullable(MDC.get(RequestIdFilter.LOG_KEY)).orElse(""));
			statement.execute();
		}
		catch (SQLException exception) {
			throw new IllegalStateException("Não foi possível registrar o contexto de auditoria.", exception);
		}
	}

	private String currentActor() {
		return Optional.ofNullable(SecurityContextHolder.getContext().getAuthentication())
				.map(Authentication::getName)
				.orElse("sistema");
	}

}
