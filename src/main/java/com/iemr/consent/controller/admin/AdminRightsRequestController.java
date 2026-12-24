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

import java.time.Clock;

import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.iemr.consent.data.rights.RightsRequestType;
import com.iemr.consent.data.rights.RightsStatus;
import com.iemr.consent.model.rights.RightsCompletionRequest;
import com.iemr.consent.model.rights.RightsDecisionRequest;
import com.iemr.consent.model.rights.RightsRequestDetail;
import com.iemr.consent.model.rights.RightsRequestPage;
import com.iemr.consent.service.rights.RightsRequestService;
import com.iemr.consent.utils.auth.AuthenticatedUser;
import com.iemr.consent.utils.auth.CurrentUser;
import com.iemr.consent.utils.http.ClientIp;
import com.iemr.consent.utils.http.TraceIdFilter;
import com.iemr.consent.utils.idempotency.IdempotencyKey;
import com.iemr.consent.utils.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;

/**
 * The review queue of the admin / grievance officer (feature 021, A11–A14): withdrawal reviews and erasure requests.
 * Called only by Common-API: besides the user's login, every call needs {@code X-Consent-Service-Key}. A decision is
 * recorded; anonymising or deleting is done by the data owners, then marked complete.
 */
@Validated
@RestController
@RequestMapping(value = "/consent/v1/admin/rights-requests", produces = MediaType.APPLICATION_JSON_VALUE)
public class AdminRightsRequestController {

	private static final String REFERENCE = "^RR[0-9]{11}$";

	private final RightsRequestService service;

	private final Clock clock;

	public AdminRightsRequestController(RightsRequestService service, Clock clock) {
		this.service = service;
		this.clock = clock;
	}

	@Operation(summary = "A11: the review queue, oldest due first")
	@GetMapping
	public ApiResponse<RightsRequestPage> search(@RequestParam(required = false) RightsStatus status,
			@RequestParam(required = false) RightsRequestType type,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size, HttpServletRequest request) {
		return ApiResponse.ok(service.search(status, type, page, size), TraceIdFilter.currentTraceId(request), clock);
	}

	@Operation(summary = "A12: one request in full (name, remarks, notes); audited")
	@GetMapping("/{referenceNo}")
	public ApiResponse<RightsRequestDetail> detail(@PathVariable @Pattern(regexp = REFERENCE) String referenceNo,
			@CurrentUser AuthenticatedUser user, HttpServletRequest request) {
		return ApiResponse.ok(service.detail(referenceNo, user, ClientIp.of(request)),
				TraceIdFilter.currentTraceId(request), clock);
	}

	@Operation(summary = "A13: decide KEEP (legal reason), ANONYMISE or DELETE (needs Idempotency-Key)")
	@PostMapping(value = "/{referenceNo}/decision", consumes = MediaType.APPLICATION_JSON_VALUE)
	public ApiResponse<RightsRequestDetail> decide(@PathVariable @Pattern(regexp = REFERENCE) String referenceNo,
			@Valid @RequestBody RightsDecisionRequest body, @CurrentUser AuthenticatedUser user,
			HttpServletRequest request) {
		IdempotencyKey.require(request);
		return ApiResponse.ok(service.decide(referenceNo, body, user, ClientIp.of(request)),
				TraceIdFilter.currentTraceId(request), clock);
	}

	@Operation(summary = "A14: the anonymisation or deletion was done (needs Idempotency-Key)")
	@PostMapping(value = "/{referenceNo}/completion", consumes = MediaType.APPLICATION_JSON_VALUE)
	public ApiResponse<RightsRequestDetail> complete(@PathVariable @Pattern(regexp = REFERENCE) String referenceNo,
			@Valid @RequestBody RightsCompletionRequest body, @CurrentUser AuthenticatedUser user,
			HttpServletRequest request) {
		IdempotencyKey.require(request);
		return ApiResponse.ok(service.complete(referenceNo, body, user, ClientIp.of(request)),
				TraceIdFilter.currentTraceId(request), clock);
	}
}
