/*
 * AMRIT – Accessible Medical Records via Integrated Technology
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

package com.iemr.consent.controller.rights;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.iemr.consent.data.rights.RightsRequestType;
import com.iemr.consent.data.rights.RightsStatus;
import com.iemr.consent.model.rights.RightsRequestView;
import com.iemr.consent.service.rights.RightsRequestService;
import com.iemr.consent.support.ConsentFixtures;
import com.iemr.consent.support.TestFixtures;
import com.iemr.consent.utils.auth.AuthenticatedUser;
import com.iemr.consent.utils.auth.CurrentUserArgumentResolver;
import com.iemr.consent.utils.exception.ErrorResponseWriter;
import com.iemr.consent.utils.exception.GlobalExceptionHandler;
import com.iemr.consent.utils.http.TraceIdFilter;

/** APIs 24 and 26: staff erasure requests and a patient's requests. */
class RightsRequestControllerTest {

	private static final String KEY = "3f2504e0-4f89-11d3-9a0c-0305e82c3301";

	private static final RightsRequestView VIEW = new RightsRequestView("RR26122312345", RightsRequestType.ERASURE,
			RightsStatus.OPEN, null, List.of("P-REM"), Instant.parse("2026-12-23T05:00:00Z"),
			Instant.parse("2027-01-22T05:00:00Z"), null, null);

	private RightsRequestService service;

	private MockMvc mvc;

	@BeforeEach
	void setUp() {
		service = mock(RightsRequestService.class);
		mvc = MockMvcBuilders.standaloneSetup(new RightsRequestController(service, TestFixtures.CLOCK))
				.setControllerAdvice(new GlobalExceptionHandler(new ErrorResponseWriter(TestFixtures.objectMapper(),
						TestFixtures.CLOCK, TestFixtures.consentProperties())))
				.setCustomArgumentResolvers(new CurrentUserArgumentResolver()).addFilters(new TraceIdFilter()).build();
	}

	@Test
	void raiseAnErasureRequest() throws Exception {
		when(service.raiseErasure(any(), eq(KEY), eq(ConsentFixtures.WORKER), anyString())).thenReturn(VIEW);

		mvc.perform(post("/consent/v1/rights-requests").requestAttr(AuthenticatedUser.ATTRIBUTE, ConsentFixtures.WORKER)
				.header("Idempotency-Key", KEY).contentType(MediaType.APPLICATION_JSON)
				.content("{\"beneficiaryRegId\":1001,\"purposeCodes\":[\"P-REM\"],\"remarks\":\"asked at desk\","
						+ "\"serviceLine\":\"MMU\"}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.referenceNo").value("RR26122312345"))
				.andExpect(jsonPath("$.data.status").value("OPEN"));
		mvc.perform(post("/consent/v1/rights-requests").requestAttr(AuthenticatedUser.ATTRIBUTE, ConsentFixtures.WORKER)
				.header("Idempotency-Key", KEY).contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void aPatientsRequests() throws Exception {
		when(service.forPatient(1001L, false)).thenReturn(List.of(VIEW));

		mvc.perform(get("/consent/v1/principals/1001/rights-requests")
				.requestAttr(AuthenticatedUser.ATTRIBUTE, ConsentFixtures.WORKER)).andExpect(status().isOk())
				.andExpect(jsonPath("$.data[0].requestType").value("ERASURE"));
	}
}
