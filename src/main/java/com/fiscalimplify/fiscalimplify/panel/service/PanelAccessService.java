package com.fiscalimplify.fiscalimplify.panel.service;

import com.fiscalimplify.fiscalimplify.commons.crypto.Digests;
import com.fiscalimplify.fiscalimplify.commons.exception.DomainRuleViolationException;
import com.fiscalimplify.fiscalimplify.panel.config.PanelProperties;
import com.fiscalimplify.fiscalimplify.panel.config.PanelSecurityConfig;
import com.fiscalimplify.fiscalimplify.panel.dto.PanelLinkDto;
import com.fiscalimplify.fiscalimplify.panel.dto.PanelSessionDto;
import com.fiscalimplify.fiscalimplify.panel.entity.PanelAccess;
import com.fiscalimplify.fiscalimplify.panel.repository.PanelAccessRepository;
import com.fiscalimplify.fiscalimplify.security.entity.AdminUser;
import com.fiscalimplify.fiscalimplify.security.enums.AdminRole;
import com.fiscalimplify.fiscalimplify.security.repository.AdminUserRepository;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gera o link de uso único, troca o link por uma sessão curta e encerra a sessão. Os códigos nunca são gravados,
 * só o resumo deles.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Service
@RequiredArgsConstructor
@Transactional
@Slf4j
public class PanelAccessService {

	private static final int TOKEN_BYTES = 32;

	private final SecureRandom random = new SecureRandom();

	private final PanelAccessRepository accessRepository;

	private final AdminUserRepository adminUserRepository;

	private final PanelProperties properties;

	public PanelLinkDto issueLink(UUID adminUserId) {
		Instant now = Instant.now();
		accessRepository.findByAdminUserIdAndRedeemedAtIsNullAndRevokedAtIsNull(adminUserId).forEach(access -> access.revoke(now));
		String token = newToken();
		PanelAccess access = accessRepository.save(new PanelAccess(adminUserId, hash(token), now.plus(properties.linkValidity())));
		log.info("Link da tela de cadastro gerado pelo administrador {}", adminUserId);
		return new PanelLinkDto(properties.page(PanelSecurityConfig.ENTRY_PAGE) + "#" + token, access.getLinkExpiresAt());
	}

	public String openSession(String linkToken) {
		Instant now = Instant.now();
		PanelAccess access = accessRepository.findByLinkHash(hash(linkToken))
				.filter(candidate -> candidate.isRedeemable(now))
				.filter(candidate -> findAdministrator(candidate).isPresent())
				.orElseThrow(() -> new DomainRuleViolationException("invalid_panel_link", "Este link não vale mais. Peça um novo ao sistema."));
		String token = newToken();
		access.openSession(hash(token), now, now.plus(properties.sessionDuration()));
		log.info("Tela de cadastro aberta pelo administrador {}", access.getAdminUserId());
		return token;
	}

	@Transactional(readOnly = true)
	public Optional<PanelSessionDto> findSession(String sessionToken) {
		return accessRepository.findBySessionHash(hash(sessionToken))
				.filter(access -> access.isSessionActive(Instant.now()))
				.flatMap(access -> findAdministrator(access)
						.map(person -> new PanelSessionDto(person.getId(), person.getExternalSubject(), person.getName(), access.getSessionExpiresAt())));
	}

	public void closeSession(String sessionToken) {
		accessRepository.findBySessionHash(hash(sessionToken)).ifPresent(access -> access.revoke(Instant.now()));
	}

	private Optional<AdminUser> findAdministrator(PanelAccess access) {
		return adminUserRepository.findById(access.getAdminUserId())
				.filter(AdminUser::isActive)
				.filter(person -> person.getRole() == AdminRole.FISCAL_ADMIN);
	}

	private String newToken() {
		byte[] content = new byte[TOKEN_BYTES];
		random.nextBytes(content);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(content);
	}

	private static String hash(String token) {
		return Digests.sha256Hex(token.getBytes(StandardCharsets.UTF_8));
	}

}
