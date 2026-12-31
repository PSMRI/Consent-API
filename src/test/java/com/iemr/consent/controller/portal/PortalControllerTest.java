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

package com.iemr.consent.controller.portal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.iemr.consent.data.consent.PurposeStatus;
import com.iemr.consent.model.portal.PortalChallengeView;
import com.iemr.consent.model.portal.PortalTokenView;
import com.iemr.consent.model.portal.PublicConsentView;
import com.iemr.consent.service.portal.PortalFixtures;
import com.iemr.consent.service.portal.PortalService;
import com.iemr.consent.support.TestFixtures;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;
import com.iemr.consent.utils.exception.ErrorResponseWriter;
import com.iemr.consent.utils.exception.GlobalExceptionHandler;
import com.iemr.consent.utils.http.TraceIdFilter;

/** Portal OTP, verification and consent view, no login. */
class PortalControllerTest {

	private static final String ID = "26122212345";

	private static final String CHALLENGE = "5f2504e0-4f89-11d3-9a0c-0305e82c3301";

	private PortalService service;

	private MockMvc mvc;

	@BeforeEach
	void setUp() {
		service = mock(PortalService.class);
		mvc = MockMvcBuilders.standaloneSetup(new PortalController(service, TestFixtures.CLOCK))
				.setControllerAdvice(new GlobalExceptionHandler(new ErrorResponseWriter(TestFixtures.objectMapper(),
						TestFixtures.CLOCK, TestFixtures.consentProperties())))
				.addFilters(new TraceIdFilter()).build();
	}

	@Test
	void requestOtp() throws Exception {
		when(service.requestOtp(ID, "9876543210", "203.0.113.7"))
				.thenReturn(new PortalChallengeView(CHALLENGE, 600));

		mvc.perform(post("/consent/v1/public/consents/" + ID + "/otp").header("X-FORWARDED-FOR", "203.0.113.7")
				.contentType(MediaType.APPLICATION_JSON).content("{\"phone\":\"9876543210\"}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.challengeId").value(CHALLENGE))
				.andExpect(jsonPath("$.data.expiresInSeconds").value(600));
	}

	@Test
	void theRealIpFromNginxWinsOverForwardedFor() throws Exception {
		when(service.requestOtp(ID, "9876543210", "198.51.100.4"))
				.thenReturn(new PortalChallengeView(CHALLENGE, 600));

		mvc.perform(post("/consent/v1/public/consents/" + ID + "/otp").header("X-Real-IP", " 198.51.100.4 ")
				.header("X-FORWARDED-FOR", "1.1.1.1, 198.51.100.4").contentType(MediaType.APPLICATION_JSON)
				.content("{\"phone\":\"9876543210\"}")).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.challengeId").value(CHALLENGE));
		mvc.perform(post("/consent/v1/public/consents/" + ID + "/otp").header("X-Real-IP", " ")
				.header("X-FORWARDED-FOR", "198.51.100.4").contentType(MediaType.APPLICATION_JSON)
				.content("{\"phone\":\"9876543210\"}")).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.challengeId").value(CHALLENGE));
	}

	@Test
	void aBadPhoneIsRefusedBeforeTheService() throws Exception {
		mvc.perform(post("/consent/v1/public/consents/" + ID + "/otp").contentType(MediaType.APPLICATION_JSON)
				.content("{\"phone\":\"12345\"}")).andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
		verifyNoInteractions(service);
	}

	@Test
	void verify() throws Exception {
		when(service.verify(eq(ID), eq(CHALLENGE), eq("123456"), anyString()))
				.thenReturn(new PortalTokenView("tok", 900));

		mvc.perform(post("/consent/v1/public/consents/" + ID + "/otp/" + CHALLENGE + "/verify")
				.contentType(MediaType.APPLICATION_JSON).content("{\"otp\":\"123456\"}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.viewToken").value("tok"))
				.andExpect(jsonPath("$.data.expiresInSeconds").value(900));
	}

	@Test
	void viewWithAndWithoutToken() throws Exception {
		when(service.view(eq(ID), eq("tok"), anyString()))
				.thenReturn(PublicConsentView.from(PortalFixtures.detail(ID), "Ramesh Kumar", java.util.Map.of(),
						java.util.List.of()));
		when(service.view(eq(ID), isNull(), anyString()))
				.thenThrow(new ConsentApiException(ErrorCode.UNAUTHENTICATED));

		mvc.perform(get("/consent/v1/public/consents/" + ID).header("X-Consent-View-Token", "tok"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.consentId").value(ID))
				.andExpect(jsonPath("$.data.beneficiaryName").value("Ramesh Kumar"))
				.andExpect(jsonPath("$.data.purposes[0].purposeCode").value("P-REG"))
				.andExpect(jsonPath("$.data.smsPhone").value("******3210"));
		mvc.perform(get("/consent/v1/public/consents/" + ID)).andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.statusCode").value(401));
	}

	@Test
	void erasureRequestNeedsAnIdempotencyKey() throws Exception {
		String key = "7c9e6679-7425-40de-944b-e07fc1f90ae7";
		when(service.requestErasure(eq(ID), eq("tok"), any(), eq(key), anyString())).thenReturn(
				new com.iemr.consent.model.rights.RightsRequestView("RR26122312345",
						com.iemr.consent.data.rights.RightsRequestType.ERASURE,
						com.iemr.consent.data.rights.RightsStatus.OPEN, null, java.util.List.of(), PortalFixtures.AT,
						PortalFixtures.AT, null, null));

		mvc.perform(post("/consent/v1/public/consents/" + ID + "/erasure-request")
				.header("X-Consent-View-Token", "tok").header("Idempotency-Key", key)
				.contentType(MediaType.APPLICATION_JSON).content("{\"remarks\":\"delete my data\"}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.referenceNo").value("RR26122312345"));
		mvc.perform(post("/consent/v1/public/consents/" + ID + "/erasure-request")
				.header("X-Consent-View-Token", "tok").contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void withdrawNeedsAnIdempotencyKeyAndReturnsTheConsent() throws Exception {
		String key = "7c9e6679-7425-40de-944b-e07fc1f90ae7";
		when(service.withdraw(eq(ID), eq("tok"), any(), eq(key), anyString()))
				.thenReturn(PublicConsentView.from(PortalFixtures.detail(ID), "Ramesh Kumar", java.util.Map.of(
						"P-REG", new PublicConsentView.Now(PurposeStatus.WITHDRAWN, PortalFixtures.AT)), java.util.List.of()));

		mvc.perform(post("/consent/v1/public/consents/" + ID + "/withdrawal").header("X-Consent-View-Token", "tok")
				.header("Idempotency-Key", key).contentType(MediaType.APPLICATION_JSON)
				.content("{\"purposeCodes\":\"ALL\",\"reason\":\"NO_LONGER_NEEDED\"}"))
				.andExpect(status().isOk()).andExpect(jsonPath("$.data.purposes[0].statusNow").value("WITHDRAWN"))
				.andExpect(jsonPath("$.data.purposes[0].canWithdraw").value(false));
		mvc.perform(post("/consent/v1/public/consents/" + ID + "/withdrawal").header("X-Consent-View-Token", "tok")
				.contentType(MediaType.APPLICATION_JSON).content("{\"purposeCodes\":\"ALL\"}"))
				.andExpect(status().isBadRequest()).andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
		Mockito.verify(service).withdraw(eq(ID), eq("tok"), any(), eq(key), anyString());
	}
}
