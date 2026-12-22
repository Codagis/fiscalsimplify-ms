package com.fiscalimplify.fiscalimplify.sefaz.service;

import com.fiscalimplify.fiscalimplify.commons.exception.ExternalServiceException;
import com.fiscalimplify.fiscalimplify.sefaz.enums.SefazService;
import com.fiscalimplify.fiscalimplify.sefaz.repository.SefazCallLogRepository;
import com.fiscalimplify.fiscalimplify.sefaz.vo.SefazReply;
import com.fiscalimplify.fiscalimplify.sefaz.vo.SefazTarget;
import com.fiscalimplify.fiscalimplify.sefaz.xml.XmlSupport;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 * Porta de saída para a SEFAZ: status, autorização síncrona e consulta por chave. O restante do sistema não
 * conhece SOAP.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SefazGateway {

	private static final String VERSION = "4.00";

	private final SefazEndpoints endpoints;

	private final SefazSoapClient soapClient;

	private final SefazCallLogRepository callLogRepository;

	public SefazReply status(SefazTarget target) {
		String message = "<consStatServ xmlns=\"%s\" versao=\"%s\"><tpAmb>%s</tpAmb><cUF>%s</cUF><xServ>STATUS</xServ></consStatServ>"
				.formatted(XmlSupport.NFE_NAMESPACE, VERSION, target.environment().getCode(), target.state().getIbgeCode());
		return call(target, SefazService.STATUS, message, null, "retConsStatServ");
	}

	public SefazReply authorize(SefazTarget target, String accessKey, String signedXml) {
		String message = "<enviNFe xmlns=\"%s\" versao=\"%s\"><idLote>%d</idLote><indSinc>1</indSinc>%s</enviNFe>"
				.formatted(XmlSupport.NFE_NAMESPACE, VERSION, System.currentTimeMillis(), signedXml);
		return call(target, SefazService.AUTHORIZATION, message, accessKey, "retEnviNFe");
	}

	public SefazReply query(SefazTarget target, String accessKey) {
		String message = "<consSitNFe xmlns=\"%s\" versao=\"%s\"><tpAmb>%s</tpAmb><xServ>CONSULTAR</xServ><chNFe>%s</chNFe></consSitNFe>"
				.formatted(XmlSupport.NFE_NAMESPACE, VERSION, target.environment().getCode(), accessKey);
		return call(target, SefazService.PROTOCOL_QUERY, message, accessKey, "retConsSitNFe");
	}

	private SefazReply call(SefazTarget target, SefazService service, String message, String accessKey, String resultElement) {
		URI endpoint = endpoints.find(target.state(), target.environment(), service);
		Instant startedAt = Instant.now();
		try {
			Document response = soapClient.send(endpoint, service, message, target.credential());
			SefazReply reply = read(response, resultElement);
			register(target, service, accessKey, reply.statusCode(), true, startedAt);
			return reply;
		}
		catch (ExternalServiceException exception) {
			register(target, service, accessKey, null, false, startedAt);
			throw exception;
		}
	}

	private SefazReply read(Document response, String resultElement) {
		Element result = XmlSupport.find(response, resultElement)
				.orElseThrow(() -> new ExternalServiceException("sefaz_unexpected_response", "A SEFAZ devolveu uma resposta inesperada.", null));
		Optional<Element> protocol = XmlSupport.find(result, "protNFe");
		Optional<Element> details = protocol.flatMap(element -> XmlSupport.find(element, "infProt"));
		Element source = details.filter(element -> describesOutcome(result)).orElse(result);
		return new SefazReply(
				XmlSupport.text(source, "cStat").orElse(""),
				XmlSupport.text(source, "xMotivo").orElse(""),
				details.flatMap(element -> XmlSupport.text(element, "chNFe")).orElse(null),
				details.flatMap(element -> XmlSupport.text(element, "nProt")).orElse(null),
				details.flatMap(element -> XmlSupport.text(element, "dhRecbto")).map(OffsetDateTime::parse).map(OffsetDateTime::toInstant).orElse(null),
				details.flatMap(element -> XmlSupport.text(element, "digVal")).orElse(null),
				protocol.map(XmlSupport::write).orElse(null));
	}

	private boolean describesOutcome(Element result) {
		return XmlSupport.text(result, "cStat").filter(Set.of("100", "104", "150")::contains).isPresent();
	}

	private void register(SefazTarget target, SefazService service, String accessKey, String statusCode, boolean succeeded, Instant startedAt) {
		Duration duration = Duration.between(startedAt, Instant.now());
		log.info("SEFAZ {} {} chave={} cStat={} em {} ms", service, target.environment(), accessKey, statusCode, duration.toMillis());
		callLogRepository.register(target, service, accessKey, statusCode, succeeded, duration);
	}

}
