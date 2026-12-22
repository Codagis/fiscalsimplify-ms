package com.fiscalimplify.fiscalimplify.support;

import com.fiscalimplify.fiscalimplify.certificate.vo.A1Credential;
import com.fiscalimplify.fiscalimplify.sefaz.enums.SefazService;
import com.fiscalimplify.fiscalimplify.sefaz.xml.XmlSupport;
import com.sun.net.httpserver.HttpsConfigurator;
import com.sun.net.httpserver.HttpsExchange;
import com.sun.net.httpserver.HttpsParameters;
import com.sun.net.httpserver.HttpsServer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.security.cert.Certificate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;
import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import org.w3c.dom.Document;

/**
 * Autorizador simulado em HTTPS com certificado de cliente obrigatório. Confere a assinatura e quem se conectou,
 * como a SEFAZ faz.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public class SefazStub {

	public static final SefazStub INSTANCE = new SefazStub();

	private final HttpsServer server;

	private final Map<String, String> authorizedDigests = new ConcurrentHashMap<>();

	private final List<String> received = Collections.synchronizedList(new ArrayList<>());

	private final AtomicReference<Behavior> behavior = new AtomicReference<>(Behavior.AUTHORIZE);

	private SefazStub() {
		try {
			server = HttpsServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
			server.setHttpsConfigurator(new HttpsConfigurator(context()) {
				@Override
				public void configure(HttpsParameters parameters) {
					SSLParameters ssl = getSSLContext().getDefaultSSLParameters();
					ssl.setNeedClientAuth(true);
					parameters.setSSLParameters(ssl);
				}
			});
			server.createContext("/", exchange -> handle((HttpsExchange) exchange));
			server.setExecutor(Executors.newFixedThreadPool(8, runnable -> {
				Thread thread = new Thread(runnable);
				thread.setDaemon(true);
				return thread;
			}));
			server.start();
		}
		catch (IOException exception) {
			throw new UncheckedIOException(exception);
		}
	}

	public enum Behavior {
		AUTHORIZE, REJECT, DENY, AUTHORIZE_AND_DROP, DROP, DUPLICATE, SERVICE_DOWN, WRONG_DIGEST
	}

	public void behave(Behavior next) {
		behavior.set(next);
	}

	public void reset() {
		behavior.set(Behavior.AUTHORIZE);
		received.clear();
	}

	public List<String> received() {
		return List.copyOf(received);
	}

	public URI address(SefazService service) {
		return URI.create("https://localhost:" + server.getAddress().getPort() + "/" + service.name());
	}

	private void handle(HttpsExchange exchange) throws IOException {
		String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
		SefazService service = SefazService.valueOf(exchange.getRequestURI().getPath().substring(1));
		received.add(service.name());
		Certificate client = exchange.getSSLSession().getPeerCertificates()[0];
		Optional<String> answer = answer(service, body, client);
		if (answer.isEmpty()) {
			exchange.sendResponseHeaders(503, -1);
			exchange.close();
			return;
		}
		byte[] content = ("<?xml version=\"1.0\" encoding=\"utf-8\"?><soap:Envelope xmlns:soap=\"http://www.w3.org/2003/05/soap-envelope\"><soap:Body>"
				+ "<nfeResultMsg xmlns=\"" + service.namespace() + "\">" + answer.get() + "</nfeResultMsg></soap:Body></soap:Envelope>").getBytes(StandardCharsets.UTF_8);
		exchange.getResponseHeaders().add("Content-Type", "application/soap+xml; charset=utf-8");
		exchange.sendResponseHeaders(200, content.length);
		exchange.getResponseBody().write(content);
		exchange.close();
	}

	private Optional<String> answer(SefazService service, String body, Certificate client) {
		return switch (service) {
			case STATUS -> Optional.of(wrap("retConsStatServ", "107", "Servico em Operacao", ""));
			case PROTOCOL_QUERY -> Optional.of(query(XmlSupport.text(XmlSupport.parse(body), "chNFe").orElseThrow()));
			case AUTHORIZATION -> authorize(body, client);
		};
	}

	private String query(String key) {
		if (!authorizedDigests.containsKey(key)) {
			return wrap("retConsSitNFe", "217", "Rejeicao: NF-e nao consta na base de dados da SEFAZ", "");
		}
		return wrap("retConsSitNFe", "100", "Autorizado o uso da NF-e", protocol(key, authorizedDigests.get(key), "100", "Autorizado o uso da NF-e", true));
	}

	private Optional<String> authorize(String body, Certificate client) {
		Document message = XmlSupport.parse(body.substring(body.indexOf("<NFe "), body.indexOf("</NFe>") + 6));
		String key = XmlSupport.find(message, "infNFe").orElseThrow().getAttribute("Id").substring(3);
		String digest = XmlSupport.text(message, "DigestValue").orElseThrow();
		if (!SignatureCheck.isValid(message, client)) {
			return Optional.of(batch(protocol(key, digest, "297", "Rejeicao: Assinatura difere do calculado", false)));
		}
		return switch (behavior.get()) {
			case AUTHORIZE -> Optional.of(register(key, digest));
			case REJECT -> Optional.of(batch(protocol(key, digest, "778", "Rejeicao: Informado NCM inexistente [nItem:1]", false)));
			case DENY -> Optional.of(batch(protocol(key, digest, "302", "Uso Denegado: Irregularidade fiscal do destinatario", true)));
			case DROP -> Optional.empty();
			case AUTHORIZE_AND_DROP -> {
				register(key, digest);
				yield Optional.empty();
			}
			case DUPLICATE -> {
				register(key, digest);
				yield Optional.of(batch(protocol(key, digest, "204", "Rejeicao: Duplicidade de NF-e", false)));
			}
			case SERVICE_DOWN -> Optional.of(wrap("retEnviNFe", "108", "Servico Paralisado Momentaneamente", ""));
			case WRONG_DIGEST -> Optional.of(batch(protocol(key, "AAAAAAAAAAAAAAAAAAAAAAAAAAA=", "100", "Autorizado o uso da NF-e", true)));
		};
	}

	private String register(String key, String digest) {
		authorizedDigests.put(key, digest);
		return batch(protocol(key, digest, "100", "Autorizado o uso da NF-e", true));
	}

	private String batch(String protocol) {
		return wrap("retEnviNFe", "104", "Lote processado", protocol);
	}

	private String wrap(String name, String code, String text, String content) {
		return "<" + name + " versao=\"4.00\" xmlns=\"" + XmlSupport.NFE_NAMESPACE + "\"><tpAmb>2</tpAmb><verAplic>SIMULADO</verAplic><cStat>" + code
				+ "</cStat><xMotivo>" + text + "</xMotivo><cUF>23</cUF>" + content + "</" + name + ">";
	}

	private String protocol(String key, String digest, String code, String text, boolean numbered) {
		String number = "";
		if (numbered) {
			number = "<nProt>323260000000001</nProt>";
		}
		return "<protNFe versao=\"4.00\"><infProt><tpAmb>2</tpAmb><verAplic>SIMULADO</verAplic><chNFe>" + key
				+ "</chNFe><dhRecbto>2026-12-22T10:00:00-03:00</dhRecbto>" + number + "<digVal>" + digest + "</digVal><cStat>" + code
				+ "</cStat><xMotivo>" + text + "</xMotivo></infProt></protNFe>";
	}

	private SSLContext context() {
		try {
			A1Credential identity = TestCertificates.credential("server");
			KeyStore keys = KeyStore.getInstance("PKCS12");
			keys.load(null, null);
			keys.setKeyEntry("server", identity.privateKey(), new char[0], identity.chain().toArray(Certificate[]::new));
			KeyManagerFactory keyManagers = KeyManagerFactory.getInstance("SunX509");
			keyManagers.init(keys, new char[0]);
			SSLContext context = SSLContext.getInstance("TLS");
			context.init(keyManagers.getKeyManagers(), new TestTrust().trustManagers(), null);
			return context;
		}
		catch (GeneralSecurityException | IOException exception) {
			throw new IllegalStateException(exception);
		}
	}

}
