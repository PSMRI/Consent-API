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

package com.iemr.consent.service.otp;

import java.util.Map;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.iemr.consent.config.ConsentProperties;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;
import com.iemr.consent.utils.http.ForwardedAuth;

/**
 * Common-API's consent OTP ({@code /beneficiaryConsent/sendConsent}, {@code /validateConsent}),
 * which has the consent SMS template and the per-number rate limit (research R1, constitution IX).
 *
 * <p>Common-API answers with its legacy body ({@code statusCode} inside HTTP 200). A wrong code
 * is HTTP 200 with a non-200 {@code statusCode}; an HTTP or network error is
 * {@code DEPENDENCY_UNAVAILABLE}. Phones, codes and bodies are never logged.</p>
 */
@Component
public class CommonApiOtpClient {

	static final String SEND_PATH = "/beneficiaryConsent/sendConsent";

	static final String VALIDATE_PATH = "/beneficiaryConsent/validateConsent";

	private static final Logger LOGGER = LoggerFactory.getLogger(CommonApiOtpClient.class);

	private static final int OK = 200;

	private static final int TOO_MANY = 429;

	/** Header with the key Common-API shares with Consent-API ({@code consent-api.service-key}). */
	static final String SERVICE_KEY_HEADER = "X-Consent-Service-Key";

	private final RestClient restClient;

	private final String serviceKey;

	public CommonApiOtpClient(RestClient commonApiRestClient, ConsentProperties properties) {
		this.restClient = commonApiRestClient;
		this.serviceKey = properties.admin().serviceKey();
	}

	/** Common-API's legacy response; only {@code statusCode} is used. */
	@JsonIgnoreProperties(ignoreUnknown = true)
	record LegacyResponse(Integer statusCode) {
	}

	/** Sends the OTP SMS. */
	public void send(String phone, ForwardedAuth auth) {
		send(phone, (Consumer<HttpHeaders>) auth::applyTo);
	}

	/**
	 * Sends the OTP SMS for the beneficiary portal (feature 020): no staff login to forward, so Consent-API
	 * identifies itself with the shared service key instead.
	 */
	public void sendAsService(String phone) {
		send(phone, this::applyServiceKey);
	}

	private void send(String phone, Consumer<HttpHeaders> headers) {
		int status = call(SEND_PATH, Map.of("mobNo", phone), headers);
		if (status == TOO_MANY) {
			throw new ConsentApiException(ErrorCode.RATE_LIMITED);
		}
		if (status != OK) {
			LOGGER.warn("Common-API OTP send failed (statusCode {})", status);
			throw new ConsentApiException(ErrorCode.DEPENDENCY_UNAVAILABLE);
		}
	}

	/** @return {@code true} when Common-API accepts the code */
	public boolean validate(String phone, String otp, ForwardedAuth auth) {
		return call(VALIDATE_PATH, Map.of("mobNo", phone, "otp", Integer.parseInt(otp)), auth::applyTo) == OK;
	}

	/** Checks a portal OTP with the shared service key (feature 020). */
	public boolean validateAsService(String phone, String otp) {
		return call(VALIDATE_PATH, Map.of("mobNo", phone, "otp", Integer.parseInt(otp)),
				this::applyServiceKey) == OK;
	}

	private void applyServiceKey(HttpHeaders headers) {
		if (serviceKey == null || serviceKey.isBlank()) {
			LOGGER.warn("consent.admin.service-key is not set; the portal OTP cannot be sent");
			throw new ConsentApiException(ErrorCode.DEPENDENCY_UNAVAILABLE);
		}
		headers.set(SERVICE_KEY_HEADER, serviceKey);
	}

	private int call(String path, Map<String, Object> body, Consumer<HttpHeaders> headers) {
		try {
			LegacyResponse response = restClient.post().uri(path).contentType(MediaType.APPLICATION_JSON)
					.headers(headers).body(body).retrieve().body(LegacyResponse.class);
			return response == null || response.statusCode() == null ? -1 : response.statusCode();
		} catch (RestClientException e) {
			LOGGER.warn("Common-API OTP call failed ({})", e.getClass().getSimpleName());
			throw new ConsentApiException(ErrorCode.DEPENDENCY_UNAVAILABLE);
		}
	}
}
