package com.fiscalimplify.fiscalimplify.storage.service;

import com.fiscalimplify.fiscalimplify.commons.exception.ExternalServiceException;
import com.fiscalimplify.fiscalimplify.storage.config.StorageProperties;
import java.net.URI;
import java.time.Duration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

/**
 * Cloudflare R2 pela API S3. O R2 não aceita chunked encoding nem os checksums padrão do SDK, por isso os dois são
 * desligados.
 *
 * @author LuisHenrique
 * @version 1.0.0
 * @since 22/12/2026
 */
public class R2DocumentStorage implements DocumentStorage {

	private final S3Client client;

	private final String bucket;

	public R2DocumentStorage(StorageProperties properties) {
		this(properties, URI.create("https://" + properties.accountId() + ".r2.cloudflarestorage.com"));
	}

	R2DocumentStorage(StorageProperties properties, URI endpoint) {
		this.bucket = properties.bucket();
		this.client = S3Client.builder()
				.endpointOverride(endpoint)
				.region(Region.of("auto"))
				.credentialsProvider(StaticCredentialsProvider.create(
						AwsBasicCredentials.create(properties.accessKeyId(), properties.secretAccessKey())))
				.serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).chunkedEncodingEnabled(false).build())
				.requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
				.responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
				.httpClientBuilder(UrlConnectionHttpClient.builder()
						.connectionTimeout(Duration.ofSeconds(10))
						.socketTimeout(Duration.ofSeconds(30)))
				.build();
	}

	@Override
	public void put(String key, byte[] content, String contentType) {
		try {
			client.putObject(PutObjectRequest.builder().bucket(bucket).key(key).contentType(contentType).build(),
					RequestBody.fromBytes(content));
		}
		catch (SdkException exception) {
			throw new ExternalServiceException("storage_unavailable", "Não foi possível guardar o arquivo.", exception);
		}
	}

	@Override
	public byte[] get(String key) {
		try {
			return client.getObjectAsBytes(GetObjectRequest.builder().bucket(bucket).key(key).build()).asByteArray();
		}
		catch (SdkException exception) {
			throw new ExternalServiceException("storage_unavailable", "Não foi possível ler o arquivo.", exception);
		}
	}

}
