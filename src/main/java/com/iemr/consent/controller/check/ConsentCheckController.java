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

import java.time.Clock;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.iemr.consent.model.check.ConsentCheckRequest;
import com.iemr.consent.model.check.ConsentCheckResult;
import com.iemr.consent.service.check.ConsentCheckService;
import com.iemr.consent.utils.http.TraceIdFilter;
import com.iemr.consent.utils.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
 * The consent check (API 25, feature 021): service lines ask before using a patient's data for a purpose (SMS
 * reminders, sharing, teleconsultation). Read only: no {@code Idempotency-Key}.
 */
@RestController
public class ConsentCheckController {

	private final ConsentCheckService service;

	private final Clock clock;

	public ConsentCheckController(ConsentCheckService service, Clock clock) {
		this.service = service;
		this.clock = clock;
	}

	@Operation(summary = "API 25: may this patient's data be used for these purposes now?")
	@PostMapping(value = "/consent/v1/check", consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	public ApiResponse<ConsentCheckResult> check(@Valid @RequestBody ConsentCheckRequest body,
			HttpServletRequest request) {
		return ApiResponse.ok(service.check(body), TraceIdFilter.currentTraceId(request), clock);
	}
}
