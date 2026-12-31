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

package com.iemr.consent.controller.access;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import com.iemr.consent.model.access.AccessLogBatch;
import com.iemr.consent.model.access.AccessLogResult;
import com.iemr.consent.service.access.DataAccessLogService;
import com.iemr.consent.utils.auth.AuthenticatedUser;
import com.iemr.consent.utils.auth.CurrentUser;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;
import com.iemr.consent.utils.http.ClientIp;
import com.iemr.consent.utils.http.TraceIdFilter;
import com.iemr.consent.utils.response.ApiResponse;
import com.iemr.consent.utils.response.FieldErrorDetail;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
<<<<<<< Updated upstream
 * Feature 022: the data-access log. Apps send who viewed, edited or printed which patient record, allowed or denied.
 * API 27 is for online apps (any service line); API 28 is the FLW mobile batch upload of entries kept on the device
=======
 * The data-access log. Apps send who viewed, edited or printed which patient record, allowed or denied.
 * One endpoint is for online apps (any service line); the other is the FLW mobile batch upload of entries kept on the device
>>>>>>> Stashed changes
 * while offline. Neither needs an {@code Idempotency-Key} header: each entry carries its own {@code clientEventId}.
 * The user is the logged-in user.
 */
@RestController
public class DataAccessLogController {

	/** Service line of the FLW mobile upload. */
	static final String FLW = "FLW";

	private final DataAccessLogService service;

	private final Clock clock;

	public DataAccessLogController(DataAccessLogService service, Clock clock) {
		this.service = service;
		this.clock = clock;
	}

	@Operation(summary = "Data-access log: 1 to 500 views, edits or prints of patient records, allowed or denied; "
<<<<<<< Updated upstream
			+ "one result per entry (front-end API 27)")
=======
			+ "one result per entry")
>>>>>>> Stashed changes
	@PostMapping(value = "/consent/v1/access-logs", consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	public ApiResponse<List<AccessLogResult>> record(@Valid @RequestBody AccessLogBatch body,
			@CurrentUser AuthenticatedUser user, HttpServletRequest request) {
		if (body.serviceLine() == null) {
			throw invalid("serviceLine", "must not be null");
		}
		return save(body, body.serviceLine(), user, request);
	}

	@Operation(summary = "FLW mobile upload of the data-access log kept on the device: 1 to 500 entries; one result "
<<<<<<< Updated upstream
			+ "per entry (front-end API 28)")
=======
			+ "per entry")
>>>>>>> Stashed changes
	@PostMapping(value = "/consent/v1/sync/mobile/accessLogs", consumes = MediaType.APPLICATION_JSON_VALUE,
			produces = MediaType.APPLICATION_JSON_VALUE)
	public ApiResponse<List<AccessLogResult>> mobile(@Valid @RequestBody AccessLogBatch body,
			@CurrentUser AuthenticatedUser user, HttpServletRequest request) {
		return save(body, FLW, user, request);
	}

	private ApiResponse<List<AccessLogResult>> save(AccessLogBatch body, String serviceLine, AuthenticatedUser user,
			HttpServletRequest request) {
		if (body.events().stream().anyMatch(Objects::isNull)) {
			throw invalid("events", "must not contain empty entries");
		}
		List<AccessLogResult> results = service.record(body.events(), serviceLine, user, ClientIp.of(request));
		return ApiResponse.ok(results, TraceIdFilter.currentTraceId(request), clock);
	}

	private static ConsentApiException invalid(String field, String message) {
		return new ConsentApiException(ErrorCode.VALIDATION_FAILED, null, null,
				List.of(new FieldErrorDetail(field, message)));
	}
}
