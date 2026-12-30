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

package com.iemr.consent.controller.sync;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.iemr.consent.model.sync.mobile.MobileGetAllRequest;
import com.iemr.consent.model.sync.mobile.MobilePatientConsents;
import com.iemr.consent.model.sync.mobile.MobileSyncRow;
import com.iemr.consent.model.sync.mobile.MobileSyncRowResult;
import com.iemr.consent.service.sync.mobile.MobileSyncService;
import com.iemr.consent.utils.auth.AuthenticatedUser;
import com.iemr.consent.utils.auth.CurrentUser;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;
import com.iemr.consent.utils.http.ClientIp;
import com.iemr.consent.utils.http.ForwardedAuth;
import com.iemr.consent.utils.http.TraceIdFilter;
import com.iemr.consent.utils.response.ApiResponse;
import com.iemr.consent.utils.response.FieldErrorDetail;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
 * Feature 012: the FLW mobile app's consent upsync (API 20) and downsync (API 21), shaped like FLW-API's
 * {@code saveAll}/{@code getAll} pairs. API 20 needs no {@code Idempotency-Key} header: each row carries its own
 * {@code localId}. API 21 is a read.
 */
@RestController
@RequestMapping(value = "/consent/v1/sync/mobile", produces = MediaType.APPLICATION_JSON_VALUE)
public class MobileConsentSyncController {

	/** The most rows in one upsync call (the same limit as API 15). */
	static final int MAX_ROWS = 100;

	private final MobileSyncService syncService;

	private final Clock clock;

	public MobileConsentSyncController(MobileSyncService syncService, Clock clock) {
		this.syncService = syncService;
		this.clock = clock;
	}

	@Operation(summary = "FLW mobile upsync: 1 to 100 consent, preference or withdrawal rows; one result per row "
			+ "(front-end API 20)")
	@PostMapping(value = "/saveAll", consumes = MediaType.APPLICATION_JSON_VALUE)
	public ApiResponse<List<MobileSyncRowResult>> saveAll(@RequestBody List<MobileSyncRow> rows,
			@CurrentUser AuthenticatedUser user, HttpServletRequest request) {
		if (rows.isEmpty() || rows.size() > MAX_ROWS || rows.stream().anyMatch(Objects::isNull)) {
			FieldErrorDetail detail = new FieldErrorDetail("rows", "must contain 1 to " + MAX_ROWS + " rows");
			throw new ConsentApiException(ErrorCode.VALIDATION_FAILED, null, null, List.of(detail));
		}
		List<MobileSyncRowResult> results = syncService.saveAll(rows, user, ClientIp.of(request),
				ForwardedAuth.from(request));
		return ApiResponse.ok(results, TraceIdFilter.currentTraceId(request), clock);
	}

	@Operation(summary = "FLW mobile downsync: consent changes between fromDate and toDate for the ASHA's patients, "
			+ "with current decisions and pending actions (front-end API 21)")
	@PostMapping(value = "/getAll", consumes = MediaType.APPLICATION_JSON_VALUE)
	public ApiResponse<List<MobilePatientConsents>> getAll(@Valid @RequestBody MobileGetAllRequest body,
			@CurrentUser AuthenticatedUser user, HttpServletRequest request) {
		return ApiResponse.ok(syncService.getAll(body, user), TraceIdFilter.currentTraceId(request), clock);
	}
}
