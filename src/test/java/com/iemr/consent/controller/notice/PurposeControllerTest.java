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

package com.iemr.consent.controller.notice;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.iemr.consent.model.notice.NoticePurposeView;
import com.iemr.consent.service.notice.NoticeService;
import com.iemr.consent.support.TestFixtures;
import com.iemr.consent.utils.http.TraceIdFilter;

/** API 22 (feature 013): the purpose master in the standard response. */
class PurposeControllerTest {

	@Test
	void listsThePurposes() throws Exception {
		NoticeService service = mock(NoticeService.class);
		MockMvc mvc = MockMvcBuilders.standaloneSetup(new PurposeController(service, TestFixtures.CLOCK))
				.addFilters(new TraceIdFilter()).build();
		when(service.purposes()).thenReturn(List.of(
				new NoticePurposeView("P-REG", "Registration", "Create your record", true, false, null),
				new NoticePurposeView("P-TELE", "Teleconsultation", "A remote doctor", false, true, 365)));

		mvc.perform(get("/consent/v1/purposes")).andExpect(status().isOk())
				.andExpect(jsonPath("$.statusCode").value(200))
				.andExpect(jsonPath("$.data[0].purposeCode").value("P-REG"))
				.andExpect(jsonPath("$.data[0].isMandatory").value(true))
				.andExpect(jsonPath("$.data[1].purposeCode").value("P-TELE"))
				.andExpect(jsonPath("$.data[1].isWithdrawable").value(true))
				.andExpect(jsonPath("$.data[1].validityDays").value(365));
	}
}
