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

package com.iemr.consent.service.notify;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Comparator;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.iemr.consent.utils.http.ForwardedAuth;

/**
 * Hands the consent SMS to Common-API's existing {@code POST /sms/sendSMS} (Principle I; feature 004, R5). Common-API
 * stores it and its scheduler sends it, so success means queued. Free text ({@code smsText}) and the number
 * ({@code alternateNo}) are sent with the project's SMS template whose name ends with {@code Consent Message}
 * (e.g. {@code Consent Message}, {@code UAT Consent Message}, {@code APL Consent Message}), looked up through
 * {@code POST /sms/getSMSTemplates}: Common-API sends the SMS with that template's DLT template ID. No such template
 * (or only deleted ones): nothing is sent. The phone and text are never logged.
 */
@Component
public class CommonApiSmsClient {

	static final String SEND_PATH = "/sms/sendSMS";

	static final String TEMPLATES_PATH = "/sms/getSMSTemplates";

	private static final Logger LOGGER = LoggerFactory.getLogger(CommonApiSmsClient.class);

	/** The consent SMS template is the project's template whose name ends with this, ignoring case. */
	static final String TEMPLATE_NAME_SUFFIX = "Consent Message";

	private static final int OK = 200;

	private final RestClient restClient;

	public CommonApiSmsClient(@Qualifier("commonApiSmsRestClient") RestClient restClient) {
		this.restClient = restClient;
	}

	/** Common-API's legacy response; only {@code statusCode} is used. */
	@JsonIgnoreProperties(ignoreUnknown = true)
	record LegacyResponse(Integer statusCode) {
	}

	/** {@code /sms/getSMSTemplates} answer; only the fields needed to pick the template are read. */
	@JsonIgnoreProperties(ignoreUnknown = true)
	record TemplatesResponse(Integer statusCode, List<TemplateRow> data) {
	}

	/** One SMS template of the project. */
	@JsonIgnoreProperties(ignoreUnknown = true)
	record TemplateRow(Integer smsTemplateID, String smsTemplateName, Boolean deleted) {
	}

	/**
	 * @return {@code true} when Common-API accepted (queued) the SMS; {@code false} on any error or time-out
	 */
	public boolean send(String text, String phone, Long beneficiaryRegId, Integer providerServiceMapId,
			String createdBy, ForwardedAuth auth) {
		Optional<Integer> templateId = templateId(providerServiceMapId, auth);
		if (templateId.isEmpty()) {
			return false;
		}
		Map<String, Object> sms = new HashMap<>();
		sms.put("smsTemplateID", templateId.get());
		sms.put("smsText", text);
		sms.put("alternateNo", phone);
		sms.put("beneficiaryRegID", beneficiaryRegId);
		sms.put("providerServiceMapID", providerServiceMapId);
		sms.put("createdBy", createdBy);
		sms.put("is1097", false);
		try {
			RestClient.RequestBodySpec call = restClient.post().uri(SEND_PATH)
					.contentType(MediaType.APPLICATION_JSON).headers(auth::applyTo);
			LegacyResponse response = call.body(List.of(sms)).retrieve().body(LegacyResponse.class);
			Integer status = response == null ? null : response.statusCode();
			if (status == null || status != OK) {
				LOGGER.warn("Common-API SMS not accepted (statusCode {})", status);
				return false;
			}
			return true;
		} catch (RestClientException e) {
			LOGGER.warn("Common-API SMS call failed ({})", e.getClass().getSimpleName());
			return false;
		}
	}

	/**
	 * The ID of the project's live SMS template whose name ends with {@link #TEMPLATE_NAME_SUFFIX} (ignoring case and
	 * outer spaces); the newest (highest ID) when several match. Empty when there is none, all are deleted, or
	 * Common-API cannot answer.
	 */
	Optional<Integer> templateId(Integer providerServiceMapId, ForwardedAuth auth) {
		if (providerServiceMapId == null) {
			LOGGER.warn("Consent SMS not sent: no providerServiceMapID to find the '*{}' SMS template",
					TEMPLATE_NAME_SUFFIX);
			return Optional.empty();
		}
		try {
			TemplatesResponse response = restClient.post().uri(TEMPLATES_PATH).contentType(MediaType.APPLICATION_JSON)
					.headers(auth::applyTo).body(Map.of("providerServiceMapID", providerServiceMapId)).retrieve()
					.body(TemplatesResponse.class);
			if (response == null || response.statusCode() == null || response.statusCode() != OK
					|| response.data() == null) {
				LOGGER.warn("Consent SMS not sent: Common-API SMS templates not available (statusCode {})",
						response == null ? null : response.statusCode());
				return Optional.empty();
			}
			Optional<Integer> id = response.data().stream().filter(Objects::nonNull)
					.filter(t -> t.smsTemplateID() != null && !Boolean.TRUE.equals(t.deleted())
							&& isConsentTemplate(t.smsTemplateName()))
					.map(TemplateRow::smsTemplateID).max(Comparator.naturalOrder());
			if (id.isEmpty()) {
				LOGGER.warn("Consent SMS not sent: no SMS template ending with '{}' for providerServiceMapID {}",
						TEMPLATE_NAME_SUFFIX, providerServiceMapId);
			}
			return id;
		} catch (RestClientException e) {
			LOGGER.warn("Common-API SMS templates call failed ({})", e.getClass().getSimpleName());
			return Optional.empty();
		}
	}

	/** Whether a template name ends with {@link #TEMPLATE_NAME_SUFFIX}, ignoring case and outer spaces. */
	static boolean isConsentTemplate(String name) {
		return name != null
				&& name.trim().toLowerCase(Locale.ROOT).endsWith(TEMPLATE_NAME_SUFFIX.toLowerCase(Locale.ROOT));
	}
}
