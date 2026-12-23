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

package com.iemr.consent.controller.check;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.iemr.consent.data.consent.PurposeStatus;
import com.iemr.consent.model.check.ConsentCheckResult;
import com.iemr.consent.service.check.ConsentCheckService;
import com.iemr.consent.support.TestFixtures;
import com.iemr.consent.utils.exception.ErrorResponseWriter;
import com.iemr.consent.utils.exception.GlobalExceptionHandler;
import com.iemr.consent.utils.http.TraceIdFilter;

/** API 25: the consent check. */
class ConsentCheckControllerTest {

	private ConsentCheckService service;

	private MockMvc mvc;

	@BeforeEach
	void setUp() {
		service = mock(ConsentCheckService.class);
		mvc = MockMvcBuilders.standaloneSetup(new ConsentCheckController(service, TestFixtures.CLOCK))
				.setControllerAdvice(new GlobalExceptionHandler(new ErrorResponseWriter(TestFixtures.objectMapper(),
						TestFixtures.CLOCK, TestFixtures.consentProperties())))
				.addFilters(new TraceIdFilter()).build();
	}

	@Test
	void checksThePurposes() throws Exception {
		when(service.check(any())).thenReturn(new ConsentCheckResult(1001L, List.of(
				new ConsentCheckResult.PurposeCheck("P-REM", false, "CONSENT_WITHDRAWN", PurposeStatus.WITHDRAWN,
						null, 3))));

		mvc.perform(post("/consent/v1/check").contentType(MediaType.APPLICATION_JSON)
				.content("{\"beneficiaryRegId\":1001,\"purposeCodes\":[\"P-REM\"]}")).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.results[0].allowed").value(false))
				.andExpect(jsonPath("$.data.results[0].reason").value("CONSENT_WITHDRAWN"));
	}

	@Test
	void purposesAreRequired() throws Exception {
		mvc.perform(post("/consent/v1/check").contentType(MediaType.APPLICATION_JSON)
				.content("{\"beneficiaryRegId\":1001,\"purposeCodes\":[]}")).andExpect(status().isBadRequest());
		verifyNoInteractions(service);
	}
}
