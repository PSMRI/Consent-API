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

import java.time.Clock;
import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.iemr.consent.model.rights.ErasureRequest;
import com.iemr.consent.model.rights.RightsRequestView;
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
import jakarta.validation.constraints.Positive;

/**
 * Erasure requests raised by staff for a beneficiary at the desk or on a call (API 24), and a patient's requests with
 * their status (API 26), feature 021. The admin / grievance officer reviews them in Admin-UI (A11–A14).
 */
@Validated
@RestController
public class RightsRequestController {

	private final RightsRequestService service;

	private final Clock clock;

	public RightsRequestController(RightsRequestService service, Clock clock) {
		this.service = service;
		this.clock = clock;
	}

	@Operation(summary = "API 24: raise an erasure request for a beneficiary (needs Idempotency-Key)")
	@PostMapping(value = "/consent/v1/rights-requests", consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	public ApiResponse<RightsRequestView> raise(@Valid @RequestBody ErasureRequest body,
			@CurrentUser AuthenticatedUser user, HttpServletRequest request) {
		String key = IdempotencyKey.require(request);
		return ApiResponse.ok(service.raiseErasure(body, key, user, ClientIp.of(request)),
				TraceIdFilter.currentTraceId(request), clock);
	}

	@Operation(summary = "API 26: a patient's rights requests (erasure requests and withdrawal reviews), newest first")
	@GetMapping(value = "/consent/v1/principals/{benRegId}/rights-requests", produces = MediaType.APPLICATION_JSON_VALUE)
	public ApiResponse<List<RightsRequestView>> forPatient(@PathVariable @Positive Long benRegId,
			HttpServletRequest request) {
		return ApiResponse.ok(service.forPatient(benRegId, false), TraceIdFilter.currentTraceId(request), clock);
	}
}
