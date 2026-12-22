package com.fiscalimplify.fiscalimplify.security.vo;

import java.util.Collection;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/**
 * Autenticação já validada, com a identidade carregada do banco e as permissões efetivas.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public class FiscalAuthentication extends AbstractAuthenticationToken {

	private final FiscalPrincipal principal;

	public FiscalAuthentication(FiscalPrincipal principal, Collection<String> authorities) {
		super(authorities.stream().map(SimpleGrantedAuthority::new).toList());
		this.principal = principal;
		setAuthenticated(true);
	}

	@Override
	public Object getCredentials() {
		return "";
	}

	@Override
	public FiscalPrincipal getPrincipal() {
		return principal;
	}

	@Override
	public String getName() {
		return principal.name();
	}

}
