package com.fiscalimplify.fiscalimplify.sefaz.enums;

import com.fiscalimplify.fiscalimplify.commons.enums.DomainEnum;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Web services da NF-e 4.00 usados nesta etapa, com o namespace e a operação do WSDL.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Getter
@RequiredArgsConstructor
public enum SefazService implements DomainEnum {

	STATUS("Status do serviço", "Informa se o autorizador está em operação.", "NFeStatusServico4", "nfeStatusServicoNF"),

	AUTHORIZATION("Autorização", "Recebe a nota e devolve o protocolo.", "NFeAutorizacao4", "nfeAutorizacaoLote"),

	PROTOCOL_QUERY("Consulta de protocolo", "Informa a situação de uma chave de acesso.", "NFeConsultaProtocolo4", "nfeConsultaNF");

	private final String label;

	private final String description;

	private final String port;

	private final String operation;

	public String namespace() {
		return "http://www.portalfiscal.inf.br/nfe/wsdl/" + port;
	}

	public String action() {
		return namespace() + "/" + operation;
	}

}
