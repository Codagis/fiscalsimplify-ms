package com.fiscalimplify.fiscalimplify.certificate.vo;

import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.util.List;

/**
 * Certificado A1 aberto em memória: assina o XML e identifica a empresa no TLS. Cada empresa usa a sua própria
 * instância.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public record A1Credential(PrivateKey privateKey, X509Certificate certificate, List<X509Certificate> chain) {

	@Override
	public String toString() {
		return "A1Credential[serial=" + certificate.getSerialNumber() + "]";
	}

}
