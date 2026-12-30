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

import java.io.IOException;
import java.time.Clock;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.iemr.consent.model.sync.EvidencePushResult;
import com.iemr.consent.model.sync.EvidenceReceiveResult;
import com.iemr.consent.service.sync.EvidenceSyncService;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;
import com.iemr.consent.utils.http.TraceIdFilter;
import com.iemr.consent.utils.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Pattern;

/**
 * Evidence files in the offline sync (feature 011). Evidence rows travel with the existing AMRIT table sync; these
 * two calls move the files, which are never stored in the database:
 * <ul>
 * <li>{@code PUT /consent/v1/sync/evidence/{evidenceId}} (central): a van or the mobile app sends the file of an
 * evidence row central already has;</li>
 * <li>{@code POST /consent/v1/sync/evidence/push} (van): MMU-API calls it after the table upload, passing its central
 * session key as {@code ServerAuthorization}.</li>
 * </ul>
 * Both need a login, like every other endpoint.
 */
@RestController
@RequestMapping(value = "/consent/v1/sync/evidence", produces = MediaType.APPLICATION_JSON_VALUE)
public class EvidenceSyncController {

	/** Header carrying the central session key, as MMU-API names it. */
	static final String SERVER_AUTHORIZATION = "ServerAuthorization";

	private final EvidenceSyncService service;

	private final Clock clock;

	public EvidenceSyncController(EvidenceSyncService service, Clock clock) {
		this.service = service;
		this.clock = clock;
	}

	@Operation(summary = "Central: receive the file of a synced evidence row (checked against its SHA-256)")
	@PutMapping(value = "/{evidenceId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ApiResponse<EvidenceReceiveResult> receive(@PathVariable String evidenceId,
			@RequestPart("file") MultipartFile file,
			@RequestParam("sha256") @Pattern(regexp = "^[0-9a-f]{64}$") String sha256,
			HttpServletRequest request) {
		EvidenceReceiveResult result = service.receive(evidenceId, sha256, bytes(file));
		return ApiResponse.ok(result, TraceIdFilter.currentTraceId(request), clock);
	}

	@Operation(summary = "Van: push pending evidence files to central (called by the MMU data sync)")
	@PostMapping("/push")
	public ApiResponse<EvidencePushResult> push(@RequestHeader(SERVER_AUTHORIZATION) String serverAuthorization,
			HttpServletRequest request) {
		EvidencePushResult result = service.push(serverAuthorization);
		return ApiResponse.ok(result, TraceIdFilter.currentTraceId(request), clock);
	}

	private static byte[] bytes(MultipartFile file) {
		try {
			return file.getBytes();
		} catch (IOException e) {
			throw new ConsentApiException(ErrorCode.MALFORMED_REQUEST);
		}
	}
}
