package com.fiscalimplify.fiscalimplify.storage.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fiscalimplify.fiscalimplify.commons.exception.DomainRuleViolationException;
import com.fiscalimplify.fiscalimplify.storage.config.StorageProperties;
import com.fiscalimplify.fiscalimplify.storage.enums.StorageType;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Armazenamento local e requisição enviada ao R2.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
class DocumentStorageTests {

	@Test
	void armazenamentoLocalNaoSaiDaPasta(@TempDir Path directory) {
		LocalDocumentStorage storage = new LocalDocumentStorage(directory);
		storage.put("xml/a.xml", new byte[] {1, 2}, "application/xml");
		assertThat(storage.get("xml/a.xml")).containsExactly(1, 2);
		assertThatThrownBy(() -> storage.get("../fora.txt")).isInstanceOf(DomainRuleViolationException.class);
	}

	@Test
	void r2RecebeOConteudoInteiroSemChunkedEAssinado() throws IOException {
		Map<String, byte[]> objects = new ConcurrentHashMap<>();
		List<String> headers = Collections.synchronizedList(new ArrayList<>());
		HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.createContext("/", exchange -> {
			String path = exchange.getRequestURI().getPath();
			byte[] body = exchange.getRequestBody().readAllBytes();
			if ("PUT".equals(exchange.getRequestMethod())) {
				headers.addAll(exchange.getRequestHeaders().keySet());
				headers.add(String.valueOf(exchange.getRequestHeaders().getFirst("Authorization")));
				objects.put(path, body);
				exchange.sendResponseHeaders(200, -1);
				exchange.close();
				return;
			}
			byte[] stored = objects.get(path);
			exchange.sendResponseHeaders(200, stored.length);
			exchange.getResponseBody().write(stored);
			exchange.close();
		});
		server.start();
		try {
			StorageProperties properties = new StorageProperties(StorageType.R2, null, "conta", "id", "segredo", "notas");
			R2DocumentStorage storage = new R2DocumentStorage(properties, URI.create("http://127.0.0.1:" + server.getAddress().getPort()));
			byte[] content = "<nfeProc/>".getBytes(StandardCharsets.UTF_8);
			storage.put("xml/a.xml", content, "application/xml");
			assertThat(objects.get("/notas/xml/a.xml")).isEqualTo(content);
			assertThat(storage.get("xml/a.xml")).isEqualTo(content);
			assertThat(String.join(" ", headers)).contains("AWS4-HMAC-SHA256", "/auto/s3/").doesNotContainIgnoringCase("X-amz-checksum");
			assertThat(properties.toString()).doesNotContain("segredo");
		}
		finally {
			server.stop(0);
		}
	}

	@Test
	void r2SemCredenciaisNaoSobe() {
		assertThatThrownBy(() -> new StorageProperties(StorageType.R2, null, "conta", "", "", "notas")).isInstanceOf(IllegalArgumentException.class);
	}

}
