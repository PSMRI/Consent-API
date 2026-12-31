/*
<<<<<<< Updated upstream
 * AMRIT – Accessible Medical Records via Integrated Technology
=======
 * AMRIT – Accessible Medical Records via Integrated Technologies
>>>>>>> Stashed changes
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

package com.iemr.consent.controller.access;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.iemr.consent.data.access.AccessAction;
import com.iemr.consent.data.access.AccessDecision;
import com.iemr.consent.data.access.DataAccessLog;
import com.iemr.consent.model.access.AccessLogEvent;
import com.iemr.consent.model.access.AccessLogResult;
import com.iemr.consent.service.access.DataAccessLogService;
import com.iemr.consent.support.ConsentFixtures;
import com.iemr.consent.support.TestFixtures;
import com.iemr.consent.utils.auth.AuthenticatedUser;
import com.iemr.consent.utils.auth.CurrentUserArgumentResolver;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;
import com.iemr.consent.utils.exception.ErrorResponseWriter;
import com.iemr.consent.utils.exception.GlobalExceptionHandler;
import com.iemr.consent.utils.http.TraceIdFilter;

class DataAccessLogControllerTest {

	private static final String EVENT = "{\"clientEventId\":\"evt-%08d\",\"beneficiaryRegId\":1001,"
			+ "\"screen\":\"ANC_VISIT\",\"action\":\"VIEW\",\"purposeCode\":\"P-REG\",\"decision\":\"DENIED\","
			+ "\"denialReason\":\"CONSENT_WITHDRAWN\",\"occurredAt\":\"2026-10-29T09:00:00Z\"}";

	private DataAccessLogService service;

	private MockMvc mvc;

	@BeforeEach
	void setUp() {
		service = mock(DataAccessLogService.class);
		mvc = MockMvcBuilders.standaloneSetup(new DataAccessLogController(service, TestFixtures.CLOCK))
				.setControllerAdvice(new GlobalExceptionHandler(new ErrorResponseWriter(TestFixtures.objectMapper(),
						TestFixtures.CLOCK, TestFixtures.consentProperties())))
				.setCustomArgumentResolvers(new CurrentUserArgumentResolver()).addFilters(new TraceIdFilter()).build();
	}

	private ResultActions send(String path, String body) throws Exception {
		return mvc.perform(post(path).requestAttr(AuthenticatedUser.ATTRIBUTE, ConsentFixtures.WORKER)
				.contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private static String events(int count) {
		return IntStream.range(0, count).mapToObj(EVENT::formatted).collect(Collectors.joining(",", "[", "]"));
	}

	@Test
	void onlineAppsSendTheirServiceLineAndGetOneResultPerEntry() throws Exception {
		DataAccessLog row = new DataAccessLog();
		row.setClientEventId("evt-00000000");
		row.setDataAccessLogId(9L);
		row.setServerReceivedAt(TestFixtures.NOW);
		when(service.record(any(), eq("MMU"), eq(ConsentFixtures.WORKER), any()))
				.thenReturn(List.of(AccessLogResult.accepted(row)));

		send("/consent/v1/access-logs", "{\"serviceLine\":\"MMU\",\"events\":" + events(1) + "}")
				.andExpect(status().isOk()).andExpect(jsonPath("$.statusCode").value(200))
				.andExpect(jsonPath("$.data[0].clientEventId").value("evt-00000000"))
				.andExpect(jsonPath("$.data[0].status").value("ACCEPTED"))
				.andExpect(jsonPath("$.data[0].serverSeq").value(9))
				.andExpect(jsonPath("$.data[0].serverReceivedAt").exists());

		@SuppressWarnings("unchecked")
		ArgumentCaptor<List<AccessLogEvent>> sent = ArgumentCaptor.forClass(List.class);
		verify(service).record(sent.capture(), eq("MMU"), eq(ConsentFixtures.WORKER), any());
		AccessLogEvent event = sent.getValue().get(0);
		assertThat(event.beneficiaryRegId()).isEqualTo(1001L);
		assertThat(event.action()).isEqualTo(AccessAction.VIEW);
		assertThat(event.decision()).isEqualTo(AccessDecision.DENIED);
		assertThat(event.denialReason()).isEqualTo("CONSENT_WITHDRAWN");
		assertThat(event.occurredAt()).isEqualTo(TestFixtures.NOW.minusSeconds(3600));
	}

	@Test
	void theMobileUploadIsAlwaysFlw() throws Exception {
		when(service.record(any(), eq("FLW"), any(), any())).thenReturn(List.of(
				AccessLogResult.rejected("evt-00000000", new ConsentApiException(ErrorCode.STATE_CONFLICT))));

		send("/consent/v1/sync/mobile/accessLogs", "{\"serviceLine\":\"MMU\",\"events\":" + events(1) + "}")
				.andExpect(status().isOk()).andExpect(jsonPath("$.data[0].status").value("REJECTED"))
				.andExpect(jsonPath("$.data[0].errorCode").value("STATE_CONFLICT"));
		send("/consent/v1/sync/mobile/accessLogs", "{\"events\":" + events(500) + "}").andExpect(status().isOk());

		verify(service, times(2)).record(any(), eq("FLW"), eq(ConsentFixtures.WORKER), any());
	}

	@Test
	void theBatchMustHoldOneToFiveHundredEntries() throws Exception {
		for (String events : List.of("[]", events(501), "null")) {
			send("/consent/v1/sync/mobile/accessLogs", "{\"events\":" + events + "}")
					.andExpect(status().isBadRequest())
					.andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
		}
		send("/consent/v1/sync/mobile/accessLogs", "{\"events\":[null]}").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error.details[0].field").value("events"));
		verifyNoInteractions(service);
	}

	@Test
	void onlineAppsMustNameAValidServiceLine() throws Exception {
		send("/consent/v1/access-logs", "{\"events\":" + events(1) + "}").andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error.details[0].field").value("serviceLine"));
		send("/consent/v1/access-logs", "{\"serviceLine\":\"M M U\",\"events\":" + events(1) + "}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
		verifyNoInteractions(service);
	}
}
