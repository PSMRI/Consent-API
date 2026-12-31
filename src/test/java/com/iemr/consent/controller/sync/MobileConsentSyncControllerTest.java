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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.iemr.consent.model.sync.mobile.MobileGetAllRequest;
import com.iemr.consent.model.sync.mobile.MobilePatientConsents;
import com.iemr.consent.model.sync.mobile.MobileRowType;
import com.iemr.consent.model.sync.mobile.MobileSyncRow;
import com.iemr.consent.model.sync.mobile.MobileSyncRowResult;
import com.iemr.consent.service.sync.mobile.MobileSyncService;
import com.iemr.consent.support.ConsentFixtures;
import com.iemr.consent.support.TestFixtures;
import com.iemr.consent.utils.auth.AuthenticatedUser;
import com.iemr.consent.utils.auth.CurrentUserArgumentResolver;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;
import com.iemr.consent.utils.exception.ErrorResponseWriter;
import com.iemr.consent.utils.exception.GlobalExceptionHandler;
import com.iemr.consent.utils.http.TraceIdFilter;

class MobileConsentSyncControllerTest {

	private static final String BASE = "/consent/v1/sync/mobile/";

	private static final String ROW = "{\"localId\":\"%s\",\"type\":\"WITHDRAWAL\",\"beneficiaryRegId\":1001,"
			+ "\"capturedAt\":\"2026-10-29T09:00:00Z\",\"withdrawal\":{\"purposeCodes\":\"ALL\",\"versions\":{}}}";

	private MobileSyncService service;

	private MockMvc mvc;

	@BeforeEach
	void setUp() {
		service = mock(MobileSyncService.class);
		mvc = MockMvcBuilders.standaloneSetup(new MobileConsentSyncController(service, TestFixtures.CLOCK))
				.setControllerAdvice(new GlobalExceptionHandler(new ErrorResponseWriter(TestFixtures.objectMapper(),
						TestFixtures.CLOCK, TestFixtures.consentProperties())))
				.setCustomArgumentResolvers(new CurrentUserArgumentResolver()).addFilters(new TraceIdFilter()).build();
	}

	private ResultActions send(String path, String body) throws Exception {
		return mvc.perform(post(BASE + path).requestAttr(AuthenticatedUser.ATTRIBUTE, ConsentFixtures.WORKER)
				.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private static String rows(int count) {
		return IntStream.range(0, count).mapToObj(i -> ROW.formatted(UUID.randomUUID()))
				.collect(Collectors.joining(",", "[", "]"));
	}

	@Test
	void saveAllAnswersOneResultPerRowWithoutIdempotencyKey() throws Exception {
		UUID id = UUID.randomUUID();
		when(service.saveAll(any(), eq(ConsentFixtures.WORKER), any(), any()))
				.thenReturn(List.of(MobileSyncRowResult.saved(id, "26120700001")));

		send("saveAll", "[" + ROW.formatted(id) + "]").andExpect(status().isOk())
				.andExpect(jsonPath("$.statusCode").value(200))
				.andExpect(jsonPath("$.data[0].localId").value(id.toString()))
				.andExpect(jsonPath("$.data[0].status").value("SAVED"))
				.andExpect(jsonPath("$.data[0].consentId").value("26120700001"));

		@SuppressWarnings("unchecked")
		ArgumentCaptor<List<MobileSyncRow>> sent = ArgumentCaptor.forClass(List.class);
		verify(service).saveAll(sent.capture(), eq(ConsentFixtures.WORKER), any(), any());
		MobileSyncRow row = sent.getValue().get(0);
		assertThat(row.localId()).isEqualTo(id);
		assertThat(row.type()).isEqualTo(MobileRowType.WITHDRAWAL);
		assertThat(row.withdrawal().purposeCodes().all()).isTrue();
		assertThat(row.captureTime()).isEqualTo(TestFixtures.NOW.minusSeconds(3600));
	}

	@Test
	void saveAllTakesOneToOneHundredRows() throws Exception {
		send("saveAll", rows(100)).andExpect(status().isOk());
		for (String body : List.of("[]", rows(101), "[null]")) {
			send("saveAll", body).andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"))
					.andExpect(jsonPath("$.error.details[0].field").value("rows"));
		}
		verify(service).saveAll(any(), any(), any(), any());
	}

	@Test
	void getAllReadsTheFlwRequestAndIgnoresOtherFields() throws Exception {
		when(service.getAll(any(), eq(ConsentFixtures.WORKER)))
				.thenReturn(List.of(new MobilePatientConsents(1001L, List.of(), List.of(), List.of())));

		send("getAll", "{\"ashaId\":42,\"villageID\":3,\"pageNo\":0,\"fromDate\":1792998000000,"
				+ "\"toDate\":\"2026-10-29T10:00:00.000Z\",\"projectId\":9}").andExpect(status().isOk())
				.andExpect(jsonPath("$.data[0].beneficiaryRegId").value(1001))
				.andExpect(jsonPath("$.data[0].pendingActions").isArray());

		ArgumentCaptor<MobileGetAllRequest> sent = ArgumentCaptor.forClass(MobileGetAllRequest.class);
		verify(service).getAll(sent.capture(), eq(ConsentFixtures.WORKER));
		assertThat(sent.getValue().ashaId()).isEqualTo(42);
		assertThat(sent.getValue().fromDate().getTime()).isEqualTo(1_792_998_000_000L);
		assertThat(sent.getValue().toDate().toInstant()).isEqualTo(TestFixtures.NOW);
		assertThat(sent.getValue().projectId()).isEqualTo(9);
	}

	@Test
	void getAllNeedsAWindow() throws Exception {
		send("getAll", "{\"fromDate\":2000}").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error.details[0].field").value("toDate"));
		send("getAll", "{\"fromDate\":2000,\"toDate\":1000}").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error.details[0].field").value("windowValid"));
		send("getAll", "{\"fromDate\":1000,\"toDate\":2000,\"projectId\":0}").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error.details[0].field").value("projectId"));
		verifyNoInteractions(service);
	}

	@Test
	void getAllRefusalComesFromTheService() throws Exception {
		when(service.getAll(any(), any())).thenThrow(new ConsentApiException(ErrorCode.ACCESS_DENIED));
		send("getAll", "{\"ashaId\":7,\"fromDate\":1000,\"toDate\":2000}").andExpect(status().isForbidden())
				.andExpect(jsonPath("$.error.code").value("ACCESS_DENIED"));
	}
}
