/*
 * AMRIT – Accessible Medical Records via Integrated Technologies
 * Integrated EHR (Electronic Health Records) Solution
 *
 * Copyright (C) "Piramal Swasthya Management and Research Institute"
 *
 * This file is part of AMRIT.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see https://www.gnu.org/licenses/.
 */

package com.iemr.consent.service.sync;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.iemr.consent.config.SyncProperties;

/**
 * Sends one evidence file from a van to central's {@code PUT /consent/v1/sync/evidence/{evidenceId}} (feature 011).
 * The van passes on the central session key MMU-API already holds for the data sync ({@code ServerAuthorization});
 * central accepts it as a server-to-server ({@code Java/}) client, as it does for MMU-API. The key and the file are
 * never logged.
 */
@Component
public class CentralEvidenceClient {

	static final String RECEIVE_PATH = "/consent/v1/sync/evidence/{evidenceId}";

	/** Central treats a {@code Java/} agent with an {@code Authorization} session key as a server or app client. */
	static final String USER_AGENT = "Java/consent-sync";

	private static final Logger LOGGER = LoggerFactory.getLogger(CentralEvidenceClient.class);

	private final RestClient restClient;

	private final ObjectMapper objectMapper;

	@Autowired
	public CentralEvidenceClient(SyncProperties properties, ObjectMapper objectMapper) {
		this(build(properties), objectMapper);
	}

	CentralEvidenceClient(RestClient restClient, ObjectMapper objectMapper) {
		this.restClient = restClient;
		this.objectMapper = objectMapper;
	}

	private static RestClient build(SyncProperties properties) {
		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(properties.timeoutMs());
		factory.setReadTimeout(properties.timeoutMs());
		String base = properties.centralBaseUrl() == null ? "" : properties.centralBaseUrl().trim();
		return RestClient.builder().baseUrl(base).requestFactory(factory).build();
	}

	/**
	 * Pushes one file.
	 *
	 * @return {@code null} when central stored it (or already had it); otherwise a short failure reason (central's
	 *         error code, {@code HTTP_<status>}, or the exception class name), never personal data
	 */
	public String push(String evidenceId, String sha256, byte[] content, String serverAuthorization) {
		MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
		form.add("file", new NamedBytes(content, evidenceId));
		form.add("sha256", sha256);
		try {
			restClient.put().uri(RECEIVE_PATH, evidenceId).contentType(MediaType.MULTIPART_FORM_DATA)
					.header(HttpHeaders.AUTHORIZATION, serverAuthorization)
					.header(HttpHeaders.USER_AGENT, USER_AGENT).body(form).retrieve()
					.toBodilessEntity();
			return null;
		} catch (RestClientResponseException e) {
			String reason = errorCode(e.getResponseBodyAsString());
			return reason != null ? reason : "HTTP_" + e.getStatusCode().value();
		} catch (RestClientException e) {
			LOGGER.warn("Evidence push to central failed ({})", e.getClass().getSimpleName());
			return e.getClass().getSimpleName();
		}
	}

	/** {@code error.code} of central's standard response body, or {@code null}. */
	private String errorCode(String body) {
		if (body == null || body.isBlank()) {
			return null;
		}
		try {
			JsonNode code = objectMapper.readTree(body).path("error").path("code");
			return code.isTextual() ? code.asText() : null;
		} catch (java.io.IOException e) {
			return null;
		}
	}

	/** File part with a name (central keeps the content type of its own evidence row). */
	static final class NamedBytes extends ByteArrayResource {

		private final String fileName;

		NamedBytes(byte[] content, String fileName) {
			super(content);
			this.fileName = fileName;
		}

		@Override
		public String getFilename() {
			return fileName;
		}

		@Override
		public boolean equals(Object other) {
			return other instanceof NamedBytes named && super.equals(other)
					&& fileName.equals(named.fileName);
		}

		@Override
		public int hashCode() {
			return 31 * super.hashCode() + fileName.hashCode();
		}
	}
}
