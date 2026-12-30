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

package com.iemr.consent.controller.sync;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.iemr.consent.model.sync.EvidencePushResult;
import com.iemr.consent.model.sync.EvidenceReceiveResult;
import com.iemr.consent.service.sync.EvidenceSyncService;
import com.iemr.consent.support.ConsentFixtures;
import com.iemr.consent.support.TestFixtures;
import com.iemr.consent.utils.auth.AuthenticatedUser;
import com.iemr.consent.utils.auth.CurrentUserArgumentResolver;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;
import com.iemr.consent.utils.exception.ErrorResponseWriter;
import com.iemr.consent.utils.exception.GlobalExceptionHandler;
import com.iemr.consent.utils.http.TraceIdFilter;

/** Evidence file sync endpoints (feature 011). */
class EvidenceSyncControllerTest {

	private static final String ID = "0f8fad5b-d9cb-469f-a165-70867728950e";

	private static final String SHA = "b".repeat(64);

	private EvidenceSyncService service;

	private MockMvc mvc;

	@BeforeEach
	void setUp() {
		service = mock(EvidenceSyncService.class);
		mvc = MockMvcBuilders.standaloneSetup(new EvidenceSyncController(service, TestFixtures.CLOCK))
				.setControllerAdvice(new GlobalExceptionHandler(new ErrorResponseWriter(TestFixtures.objectMapper(),
						TestFixtures.CLOCK, TestFixtures.consentProperties())))
				.setCustomArgumentResolvers(new CurrentUserArgumentResolver()).addFilters(new TraceIdFilter()).build();
	}

	@Test
	void receiveStoresThePushedFile() throws Exception {
		when(service.receive(eq(ID), eq(SHA), any())).thenReturn(new EvidenceReceiveResult(ID, false));

		mvc.perform(multipart(HttpMethod.PUT, "/consent/v1/sync/evidence/" + ID)
				.file(new MockMultipartFile("file", ID, "application/octet-stream", "abc".getBytes()))
				.param("sha256", SHA).requestAttr(AuthenticatedUser.ATTRIBUTE, ConsentFixtures.WORKER))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.evidenceId").value(ID))
				.andExpect(jsonPath("$.data.alreadyReceived").value(false));
	}

	@Test
	void unreadableFileIsMalformed() throws Exception {
		MockMultipartFile broken = new MockMultipartFile("file", "x", "image/png", "abc".getBytes()) {
			@Override
			public byte[] getBytes() throws IOException {
				throw new IOException("disk");
			}
		};
		mvc.perform(multipart(HttpMethod.PUT, "/consent/v1/sync/evidence/" + ID).file(broken).param("sha256", SHA)
				.requestAttr(AuthenticatedUser.ATTRIBUTE, ConsentFixtures.WORKER))
				.andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("MALFORMED_REQUEST"));
	}

	@Test
	void pushReturnsTheCounts() throws Exception {
		when(service.push("central-key")).thenReturn(new EvidencePushResult(2, 1, 1));

		mvc.perform(post("/consent/v1/sync/evidence/push").header("ServerAuthorization", "central-key")
				.requestAttr(AuthenticatedUser.ATTRIBUTE, ConsentFixtures.WORKER))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.pushed").value(2))
				.andExpect(jsonPath("$.data.failed").value(1)).andExpect(jsonPath("$.data.pending").value(1));
		verify(service).push("central-key");
	}

	@Test
	void pushOnCentralIsAConflict() throws Exception {
		when(service.push("k")).thenThrow(new ConsentApiException(ErrorCode.STATE_CONFLICT));

		mvc.perform(post("/consent/v1/sync/evidence/push").header("ServerAuthorization", "k")
				.requestAttr(AuthenticatedUser.ATTRIBUTE, ConsentFixtures.WORKER))
				.andExpect(status().isConflict());
	}
}
