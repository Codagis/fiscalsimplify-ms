package com.fiscalimplify.fiscalimplify.certificate.dto;

import com.fiscalimplify.fiscalimplify.certificate.entity.CompanyCertificate;
import com.fiscalimplify.fiscalimplify.company.dto.IssuerRequest;

/**
 * Conteúdo do arquivo de dados guardado ao lado do certificado: o cadastro da empresa, os metadados do certificado e
 * o que é preciso para abri-lo com a chave mestra. A senha só aparece cifrada.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record CompanyDossier(IssuerRequest company, CertificateDto certificate, Protection protection) {

	public static CompanyDossier of(IssuerRequest company, CertificateDto description, CompanyCertificate certificate) {
		return new CompanyDossier(company, description, new Protection(certificate.getStorageKey(), certificate.cipherContext(),
				certificate.getEncryptedPassword(), certificate.getWrappedDataKey(), certificate.getMasterKeyId()));
	}

	/**
	 * Dados cifrados do certificado. Sem a chave mestra, que nunca sai do servidor, não servem para nada.
	 *
	 * @author LuisHenrique
	 * @version 1.0.0
	 * @since 22/12/2026
	 */
	public record Protection(String file, String context, String encryptedPassword, String wrappedDataKey, String masterKeyId) {
	}

}
