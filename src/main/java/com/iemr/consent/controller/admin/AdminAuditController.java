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

import java.time.Clock;

import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.iemr.consent.model.audit.AuditIntegrityReport;
import com.iemr.consent.model.audit.DpoExport;
import com.iemr.consent.model.audit.ExportReason;
import com.iemr.consent.service.audit.DpoAuditService;
import com.iemr.consent.utils.auth.AuthenticatedUser;
import com.iemr.consent.utils.auth.CurrentUser;
import com.iemr.consent.utils.http.ClientIp;
import com.iemr.consent.utils.http.TraceIdFilter;
import com.iemr.consent.utils.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Positive;

/**
<<<<<<< Updated upstream
 * The DPO's audit tools (feature 023, A15–A16): the audit-log integrity check and one patient's export for an audit or
=======
 * The DPO's audit tools: the audit-log integrity check and one patient's export for an audit or
>>>>>>> Stashed changes
 * a regulator request. Called only by Common-API, which checks the DPO role: besides the user's login, every call
 * needs {@code X-Consent-Service-Key}.
 */
@Validated
@RestController
@RequestMapping(value = "/consent/v1/admin", produces = MediaType.APPLICATION_JSON_VALUE)
public class AdminAuditController {

	private final DpoAuditService service;

	private final Clock clock;

	public AdminAuditController(DpoAuditService service, Clock clock) {
		this.service = service;
		this.clock = clock;
	}

<<<<<<< Updated upstream
	@Operation(summary = "A15: check every audit-log entry is unchanged and linked to the one before it")
=======
	@Operation(summary = "Check every audit-log entry is unchanged and linked to the one before it")
>>>>>>> Stashed changes
	@GetMapping("/audit-log/integrity")
	public ApiResponse<AuditIntegrityReport> integrity(HttpServletRequest request) {
		return ApiResponse.ok(service.verifyAuditLog(), TraceIdFilter.currentTraceId(request), clock);
	}

<<<<<<< Updated upstream
	@Operation(summary = "A16: one patient's consent history, proofs, audit entries and integrity check; audited with the reason")
=======
	@Operation(summary = "One patient's consent history, proofs, audit entries and integrity check; audited with the reason")
>>>>>>> Stashed changes
	@GetMapping("/principals/{benRegId}/export")
	public ApiResponse<DpoExport> export(@PathVariable @Positive Long benRegId, @RequestParam ExportReason reason,
			@CurrentUser AuthenticatedUser user, HttpServletRequest request) {
		return ApiResponse.ok(service.export(benRegId, reason, user, ClientIp.of(request)),
				TraceIdFilter.currentTraceId(request), clock);
	}
}
