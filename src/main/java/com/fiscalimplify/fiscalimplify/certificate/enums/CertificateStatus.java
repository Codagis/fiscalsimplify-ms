package com.fiscalimplify.fiscalimplify.certificate.enums;

import com.fiscalimplify.fiscalimplify.commons.enums.LifecycleEnum;
import java.util.Set;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Situação do certificado guardado. O vencimento é calculado pela data, não é um estado.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum CertificateStatus implements LifecycleEnum<CertificateStatus> {

	ACTIVE("Ativo", "Usado para assinar e transmitir."),

	REPLACED("Substituído", "Trocado por um certificado mais novo.");

	private final String label;

	private final String description;

	@Override
	public Set<CertificateStatus> nextStates() {
		if (this == ACTIVE) {
			return Set.of(REPLACED);
		}
		return Set.of();
	}

}
