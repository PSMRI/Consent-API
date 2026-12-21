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

import com.iemr.consent.model.notice.LanguageView;
import com.iemr.consent.service.notice.NoticeService;
import com.iemr.consent.support.TestFixtures;
import com.iemr.consent.utils.http.TraceIdFilter;

/** API 23 (feature 018): the language master in the standard response. */
class LanguageControllerTest {

	@Test
	void listsTheLanguages() throws Exception {
		NoticeService service = mock(NoticeService.class);
		MockMvc mvc = MockMvcBuilders.standaloneSetup(new LanguageController(service, TestFixtures.CLOCK))
				.addFilters(new TraceIdFilter()).build();
		when(service.languageMaster()).thenReturn(List.of(
				new LanguageView("en", "English", "English", "Latin", "LTR", true, 1),
				new LanguageView("ur", "Urdu", "اردو", "Perso-Arabic", "RTL", false, 23)));

		mvc.perform(get("/consent/v1/languages")).andExpect(status().isOk())
				.andExpect(jsonPath("$.statusCode").value(200))
				.andExpect(jsonPath("$.data[0].languageCode").value("en"))
				.andExpect(jsonPath("$.data[0].mandatory").value(true))
				.andExpect(jsonPath("$.data[0].displayRank").value(1))
				.andExpect(jsonPath("$.data[1].nativeName").value("اردو"))
				.andExpect(jsonPath("$.data[1].script").value("Perso-Arabic"))
				.andExpect(jsonPath("$.data[1].textDirection").value("RTL"));
	}
}
