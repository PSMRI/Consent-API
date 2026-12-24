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

package com.iemr.consent.controller.admin;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.iemr.consent.data.rights.RightsChannel;
import com.iemr.consent.data.rights.RightsDecision;
import com.iemr.consent.data.rights.RightsRequestType;
import com.iemr.consent.data.rights.RightsStatus;
import com.iemr.consent.model.rights.RightsRequestDetail;
import com.iemr.consent.model.rights.RightsRequestPage;
import com.iemr.consent.model.rights.RightsRequestSummary;
import com.iemr.consent.service.rights.RightsRequestService;
import com.iemr.consent.support.ConsentFixtures;
import com.iemr.consent.support.TestFixtures;
import com.iemr.consent.utils.auth.AuthenticatedUser;
import com.iemr.consent.utils.auth.CurrentUserArgumentResolver;
import com.iemr.consent.utils.auth.ServiceKeyInterceptor;
import com.iemr.consent.utils.exception.ErrorResponseWriter;
import com.iemr.consent.utils.exception.GlobalExceptionHandler;
import com.iemr.consent.utils.http.TraceIdFilter;

/** A11–A14: the review queue behind the service key. */
class AdminRightsRequestControllerTest {

	private static final String BASE = "/consent/v1/admin/rights-requests";

	private static final String REF = "RR26122312345";

	private static final String KEY = "3f2504e0-4f89-11d3-9a0c-0305e82c3301";

	private static final Instant AT = Instant.parse("2026-12-23T05:00:00Z");

	static final RightsRequestDetail DETAIL = new RightsRequestDetail(REF, RightsRequestType.ERASURE,
			RightsChannel.PORTAL, 1001L, "Ramesh Kumar", "26122212345", List.of(), "MMU", 1714, 7, 0L, "delete it",
			RightsStatus.ACTION_PENDING, AT, AT, false, RightsDecision.DELETE, null, null, 42L, AT, null, null, null);

	private RightsRequestService service;

	private MockMvc mvc;

	@BeforeEach
	void setUp() {
		service = mock(RightsRequestService.class);
		mvc = MockMvcBuilders.standaloneSetup(new AdminRightsRequestController(service, TestFixtures.CLOCK))
				.addMappedInterceptors(new String[] { "/consent/v1/admin/**" },
						new ServiceKeyInterceptor(TestFixtures.consentProperties()))
				.setControllerAdvice(new GlobalExceptionHandler(new ErrorResponseWriter(TestFixtures.objectMapper(),
						TestFixtures.CLOCK, TestFixtures.consentProperties())))
				.setCustomArgumentResolvers(new CurrentUserArgumentResolver()).addFilters(new TraceIdFilter()).build();
	}

	private static MockHttpServletRequestBuilder admin(MockHttpServletRequestBuilder request) {
		return request.requestAttr(AuthenticatedUser.ATTRIBUTE, ConsentFixtures.WORKER)
				.header(ServiceKeyInterceptor.HEADER, TestFixtures.SERVICE_KEY);
	}

	@Test
	void searchTheQueue() throws Exception {
		when(service.search(RightsStatus.OPEN, RightsRequestType.ERASURE, 0, 20)).thenReturn(new RightsRequestPage(
				List.of(new RightsRequestSummary(REF, RightsRequestType.ERASURE, RightsChannel.PORTAL, 1001L, null,
						List.of(), "MMU", RightsStatus.OPEN, null, AT, AT, true)),
				0, 20, 1));

		mvc.perform(admin(get(BASE).param("status", "OPEN").param("type", "ERASURE"))).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.items[0].referenceNo").value(REF))
				.andExpect(jsonPath("$.data.items[0].overdue").value(true))
				.andExpect(jsonPath("$.data.total").value(1));
	}

	@Test
	void theServiceKeyIsRequired() throws Exception {
		mvc.perform(get(BASE).requestAttr(AuthenticatedUser.ATTRIBUTE, ConsentFixtures.WORKER))
				.andExpect(status().isForbidden());
		verifyNoInteractions(service);
	}

	@Test
	void detailDecideAndComplete() throws Exception {
		when(service.detail(eq(REF), eq(ConsentFixtures.WORKER), anyString())).thenReturn(DETAIL);
		when(service.decide(eq(REF), any(), eq(ConsentFixtures.WORKER), anyString())).thenReturn(DETAIL);
		when(service.complete(eq(REF), any(), eq(ConsentFixtures.WORKER), anyString())).thenReturn(DETAIL);

		mvc.perform(admin(get(BASE + "/" + REF))).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.beneficiaryName").value("Ramesh Kumar"));
		mvc.perform(admin(post(BASE + "/" + REF + "/decision")).header("Idempotency-Key", KEY)
				.contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"DELETE\"}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("ACTION_PENDING"));
		mvc.perform(admin(post(BASE + "/" + REF + "/completion")).header("Idempotency-Key", KEY)
				.contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"Deleted in MMU\"}"))
				.andExpect(status().isOk());
	}

	@Test
	void keepNeedsALegalReasonAndWritesNeedAKey() throws Exception {
		mvc.perform(admin(post(BASE + "/" + REF + "/decision")).header("Idempotency-Key", KEY)
				.contentType(MediaType.APPLICATION_JSON).content("{\"decision\":\"KEEP\"}"))
				.andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
		mvc.perform(admin(post(BASE + "/" + REF + "/decision")).contentType(MediaType.APPLICATION_JSON)
				.content("{\"decision\":\"DELETE\"}")).andExpect(status().isBadRequest());
		mvc.perform(admin(post(BASE + "/" + REF + "/completion")).contentType(MediaType.APPLICATION_JSON)
				.content("{\"note\":\"done\"}")).andExpect(status().isBadRequest());
		verifyNoInteractions(service);
	}
}
