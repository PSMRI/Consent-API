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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.iemr.consent.config.SyncProperties;
import com.iemr.consent.support.TestFixtures;

/** Pushing one evidence file to central (feature 011). */
class CentralEvidenceClientTest {

	private static final String ID = "0f8fad5b-d9cb-469f-a165-70867728950e";

	private static final String URL = "https://central/consentapi/consent/v1/sync/evidence/" + ID;

	private MockRestServiceServer server;

	private CentralEvidenceClient client;

	@BeforeEach
	void setUp() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://central/consentapi");
		server = MockRestServiceServer.bindTo(builder).build();
		client = new CentralEvidenceClient(builder.build(), TestFixtures.objectMapper());
	}

	private String push() {
		return client.push(ID, "a".repeat(64), "abc".getBytes(), "central-key");
	}

	@Test
	void storedFileIsSuccess() {
		server.expect(requestTo(URL)).andExpect(method(HttpMethod.PUT))
				.andExpect(header("Authorization", "central-key"))
				.andExpect(header("User-Agent", CentralEvidenceClient.USER_AGENT))
				.andRespond(withSuccess("{\"success\":true}", MediaType.APPLICATION_JSON));

		assertThat(push()).isNull();
		server.verify();
	}

	@Test
	void centralErrorCodeIsTheReason() {
		server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.UNPROCESSABLE_ENTITY)
				.contentType(MediaType.APPLICATION_JSON).body("{\"error\":{\"code\":\"EVIDENCE_HASH_MISMATCH\"}}"));

		assertThat(push()).isEqualTo("EVIDENCE_HASH_MISMATCH");
	}

	@Test
	void otherwiseTheHttpStatusIsTheReason() {
		server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.BAD_GATEWAY));
		assertThat(push()).isEqualTo("HTTP_502");
		setUp();
		server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.NOT_FOUND).body("<html/>"));
		assertThat(push()).isEqualTo("HTTP_404");
		setUp();
		server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.UNAUTHORIZED)
				.contentType(MediaType.APPLICATION_JSON).body("{\"error\":{\"code\":5}}"));
		assertThat(push()).isEqualTo("HTTP_401");
	}

	@Test
	void networkFailureIsTheExceptionClass() {
		server.expect(requestTo(URL)).andRespond(withException(new IOException("down")));

		assertThat(push()).isEqualTo("ResourceAccessException");
	}

	@Test
	void builtFromSettings() {
		CentralEvidenceClient built = new CentralEvidenceClient(
				new SyncProperties(1, null, null, " https://central ", 10, 500), TestFixtures.objectMapper());
		assertThat(built).isNotNull();
		assertThat(new CentralEvidenceClient(new SyncProperties(1, null, null, null, 10, 500),
				TestFixtures.objectMapper())).isNotNull();
	}

	@Test
	void filePartKeepsItsName() {
		CentralEvidenceClient.NamedBytes part = new CentralEvidenceClient.NamedBytes("abc".getBytes(), ID);
		assertThat(part.getFilename()).isEqualTo(ID);
		assertThat(part).isEqualTo(new CentralEvidenceClient.NamedBytes("abc".getBytes(), ID))
				.hasSameHashCodeAs(new CentralEvidenceClient.NamedBytes("abc".getBytes(), ID))
				.isNotEqualTo(new CentralEvidenceClient.NamedBytes("abc".getBytes(), "other"))
				.isNotEqualTo(new CentralEvidenceClient.NamedBytes("xyz".getBytes(), ID)).isNotEqualTo("abc");
	}
}
