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

package com.iemr.consent.controller.admin;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.iemr.consent.model.audit.AuditIntegrityReport;
import com.iemr.consent.model.audit.AuditProblem;
import com.iemr.consent.model.audit.AuditProblemType;
import com.iemr.consent.model.audit.DpoExport;
import com.iemr.consent.model.audit.ExportReason;
import com.iemr.consent.model.principal.PatientConsents;
import com.iemr.consent.service.audit.DpoAuditService;
import com.iemr.consent.support.ConsentFixtures;
import com.iemr.consent.support.TestFixtures;
import com.iemr.consent.utils.auth.AuthenticatedUser;
import com.iemr.consent.utils.auth.CurrentUserArgumentResolver;
import com.iemr.consent.utils.auth.ServiceKeyInterceptor;
import com.iemr.consent.utils.exception.ErrorResponseWriter;
import com.iemr.consent.utils.exception.GlobalExceptionHandler;
import com.iemr.consent.utils.http.TraceIdFilter;

<<<<<<< Updated upstream
/** A15–A16: the DPO's audit tools behind the service key. */
=======
/** The DPO's audit tools behind the service key. */
>>>>>>> Stashed changes
class AdminAuditControllerTest {

	private DpoAuditService service;

	private MockMvc mvc;

	@BeforeEach
	void setUp() {
		service = mock(DpoAuditService.class);
		mvc = MockMvcBuilders.standaloneSetup(new AdminAuditController(service, TestFixtures.CLOCK))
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
	void integrityReportsTheBrokenEntries() throws Exception {
		when(service.verifyAuditLog()).thenReturn(new AuditIntegrityReport(false, 12, 2, TestFixtures.NOW,
				List.of(new AuditProblem(7L, "CENTRAL", AuditProblemType.CONTENT_CHANGED)), false));

		mvc.perform(admin(get("/consent/v1/admin/audit-log/integrity"))).andExpect(status().isOk())
				.andExpect(jsonPath("$.data.intact").value(false))
				.andExpect(jsonPath("$.data.entriesChecked").value(12))
				.andExpect(jsonPath("$.data.problems[0].entryId").value(7))
				.andExpect(jsonPath("$.data.problems[0].problem").value("CONTENT_CHANGED"));
	}

	@Test
	void exportIsForOnePatient() throws Exception {
		when(service.export(eq(1001L), eq(ExportReason.AUDIT), eq(ConsentFixtures.WORKER), any()))
				.thenReturn(new DpoExport(1001L, TestFixtures.NOW, 42L, new PatientConsents(List.of(), List.of()), List.of(), List.of(),
				new AuditIntegrityReport(true, 0, 0, TestFixtures.NOW, List.of(), false)));

		mvc.perform(admin(get("/consent/v1/admin/principals/1001/export").param("reason", "AUDIT")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.data.beneficiaryRegId").value(1001))
				.andExpect(jsonPath("$.data.generatedBy").value(42))
				.andExpect(jsonPath("$.data.integrity.intact").value(true));
	}

	@Test
	void exportNeedsAKnownReason() throws Exception {
		mvc.perform(admin(get("/consent/v1/admin/principals/1001/export"))).andExpect(status().isBadRequest());
		mvc.perform(admin(get("/consent/v1/admin/principals/1001/export").param("reason", "CURIOUS")))
				.andExpect(status().isBadRequest());
		verifyNoInteractions(service);
	}

	@Test
	void withoutTheServiceKeyNothingIsServed() throws Exception {
		mvc.perform(get("/consent/v1/admin/audit-log/integrity").requestAttr(AuthenticatedUser.ATTRIBUTE,
				ConsentFixtures.WORKER)).andExpect(status().isForbidden());
		verifyNoInteractions(service);
	}
}
