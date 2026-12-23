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

package com.iemr.consent.controller.portal;

import java.time.Clock;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.iemr.consent.model.otp.OtpVerifyRequest;
import com.iemr.consent.model.portal.PortalChallengeView;
import com.iemr.consent.model.portal.PortalErasureRequest;
import com.iemr.consent.model.portal.PortalOtpRequest;
import com.iemr.consent.model.portal.PortalTokenView;
import com.iemr.consent.model.portal.PortalWithdrawalRequest;
import com.iemr.consent.model.portal.PublicConsentView;
import com.iemr.consent.model.rights.RightsRequestView;
import com.iemr.consent.service.portal.PortalService;
import com.iemr.consent.utils.http.ClientIp;
import com.iemr.consent.utils.idempotency.IdempotencyKey;
import com.iemr.consent.utils.http.TraceIdFilter;
import com.iemr.consent.utils.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;

/**
 * Beneficiary portal APIs P1–P5 (feature 020), opened from the consent SMS link. No login: the beneficiary proves the
 * phone the SMS went to with an OTP, then, with the view token, reads that one consent, may withdraw its purposes and
 * may ask for erasure of their data.
 */
@RestController
@RequestMapping(value = "/consent/v1/public/consents", produces = MediaType.APPLICATION_JSON_VALUE)
public class PortalController {

	/** Header carrying the token from P2. */
	public static final String VIEW_TOKEN_HEADER = "X-Consent-View-Token";

	private static final String CONSENT_ID = "^[0-9A-Za-z-]{11,36}$";

	private static final String UUID = "^[0-9a-fA-F-]{36}$";

	private final PortalService portalService;

	private final Clock clock;

	public PortalController(PortalService portalService, Clock clock) {
		this.portalService = portalService;
		this.clock = clock;
	}

	/**
	 * The client's IP for the portal limits: {@code X-Real-IP}, which Nginx sets to the connecting address
	 * ({@code proxy.conf}) and a browser cannot forge, else the usual {@link ClientIp}.
	 */
	static String clientIp(HttpServletRequest request) {
		String real = request.getHeader("X-Real-IP");
		return real != null && !real.isBlank() ? real.trim() : ClientIp.of(request);
	}

	@Operation(summary = "P1: send an OTP to the phone the consent SMS went to (same answer if it does not match)")
	@PostMapping(value = "/{consentId}/otp", consumes = MediaType.APPLICATION_JSON_VALUE)
	public ApiResponse<PortalChallengeView> requestOtp(@PathVariable @Pattern(regexp = CONSENT_ID) String consentId,
			@Valid @RequestBody PortalOtpRequest body, HttpServletRequest request) {
		return ApiResponse.ok(portalService.requestOtp(consentId, body.phone(), clientIp(request)),
				TraceIdFilter.currentTraceId(request), clock);
	}

	@Operation(summary = "P2: check the OTP; returns the view token for this consent")
	@PostMapping(value = "/{consentId}/otp/{challengeId}/verify", consumes = MediaType.APPLICATION_JSON_VALUE)
	public ApiResponse<PortalTokenView> verify(@PathVariable @Pattern(regexp = CONSENT_ID) String consentId,
			@PathVariable @Pattern(regexp = UUID) String challengeId,
			@Valid @RequestBody OtpVerifyRequest body, HttpServletRequest request) {
		return ApiResponse.ok(portalService.verify(consentId, challengeId, body.otp(), clientIp(request)),
				TraceIdFilter.currentTraceId(request), clock);
	}

	@Operation(summary = "P3: the consent, with the view token in X-Consent-View-Token")
	@GetMapping("/{consentId}")
	public ApiResponse<PublicConsentView> view(@PathVariable @Pattern(regexp = CONSENT_ID) String consentId,
			@RequestHeader(name = VIEW_TOKEN_HEADER, required = false) String viewToken,
			HttpServletRequest request) {
		return ApiResponse.ok(portalService.view(consentId, viewToken, clientIp(request)),
				TraceIdFilter.currentTraceId(request), clock);
	}

	@Operation(summary = "P4: the beneficiary withdraws purposes of this consent (X-Consent-View-Token, Idempotency-Key)")
	@PostMapping(value = "/{consentId}/withdrawal", consumes = MediaType.APPLICATION_JSON_VALUE)
	public ApiResponse<PublicConsentView> withdraw(@PathVariable @Pattern(regexp = CONSENT_ID) String consentId,
			@RequestHeader(name = VIEW_TOKEN_HEADER, required = false) String viewToken,
			@Valid @RequestBody PortalWithdrawalRequest body, HttpServletRequest request) {
		String key = IdempotencyKey.require(request);
		return ApiResponse.ok(portalService.withdraw(consentId, viewToken, body, key, clientIp(request)),
				TraceIdFilter.currentTraceId(request), clock);
	}

	@Operation(summary = "P5: the beneficiary asks for their data to be erased (X-Consent-View-Token, Idempotency-Key)")
	@PostMapping(value = "/{consentId}/erasure-request", consumes = MediaType.APPLICATION_JSON_VALUE)
	public ApiResponse<RightsRequestView> requestErasure(@PathVariable @Pattern(regexp = CONSENT_ID) String consentId,
			@RequestHeader(name = VIEW_TOKEN_HEADER, required = false) String viewToken,
			@Valid @RequestBody PortalErasureRequest body, HttpServletRequest request) {
		String key = IdempotencyKey.require(request);
		return ApiResponse.ok(portalService.requestErasure(consentId, viewToken, body, key, clientIp(request)),
				TraceIdFilter.currentTraceId(request), clock);
	}
}
