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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;
import java.net.SocketTimeoutException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import com.iemr.consent.config.CommonApiClientConfig;
import com.iemr.consent.support.LogCapture;
import com.iemr.consent.support.TestFixtures;
import com.iemr.consent.utils.http.ForwardedAuth;

/** Handing the consent SMS to Common-API's /sms/sendSMS (feature 004, R5). */
class CommonApiSmsClientTest {

	private static final String PHONE = "9876543210";

	private static final String TEXT = "Consent ID: c-1. Grievance: Officer 1800";

	private static final ForwardedAuth AUTH = new ForwardedAuth("jwt.value", "session-key", "Mozilla");

	@RegisterExtension
	final LogCapture logs = new LogCapture();

	private MockRestServiceServer server;

	private CommonApiSmsClient client;

	@BeforeEach
	void setUp() {
		RestClient.Builder builder = RestClient.builder().baseUrl("http://common");
		server = MockRestServiceServer.bindTo(builder).build();
		client = new CommonApiSmsClient(builder.build());
	}

	private static String legacy(int statusCode) {
		return "{\"statusCode\":" + statusCode + ",\"status\":\"x\",\"errorMessage\":\"x\",\"data\":null}";
	}

	/**
	 * The project's SMS templates: another one, a deleted consent one (90), a name that only contains the words, and
	 * two live consent ones: the newest (77) is used.
	 */
	private static final String TEMPLATES = "{\"statusCode\":200,\"status\":\"Success\",\"errorMessage\":\"Success\","
			+ "\"data\":[{\"smsTemplateID\":5,\"smsTemplateName\":\"Prescription\",\"deleted\":false},"
			+ "{\"smsTemplateID\":90,\"smsTemplateName\":\"UAT Consent Message\",\"deleted\":true},"
			+ "{\"smsTemplateID\":95,\"smsTemplateName\":\"Consent Message reminder\",\"deleted\":false},"
			+ "{\"smsTemplateID\":60,\"smsTemplateName\":\"Consent Message\",\"deleted\":false},"
			+ "{\"smsTemplateID\":77,\"smsTemplateName\":\" uat consent message \",\"deleted\":false,"
			+ "\"smsTemplate\":\"x\",\"smsType\":{\"smsTypeID\":3}}]}";

	private void expectTemplates(String answer) {
		server.expect(requestTo("http://common/sms/getSMSTemplates")).andExpect(method(HttpMethod.POST))
				.andExpect(header("JwtToken", "jwt.value"))
				.andExpect(content().json("{\"providerServiceMapID\":1}", true))
				.andRespond(withSuccess(answer, MediaType.APPLICATION_JSON));
	}

	@Test
	@DisplayName("C1: one free-text SMS under the newest '... Consent Message' template, with the login forwarded")
	void sendsOneFreeTextSms() {
		expectTemplates(TEMPLATES);
		server.expect(requestTo("http://common/sms/sendSMS")).andExpect(method(HttpMethod.POST))
				.andExpect(header("JwtToken", "jwt.value")).andExpect(header("Authorization", "session-key"))
				.andExpect(content().json("[{\"smsTemplateID\":77,\"smsText\":\"" + TEXT + "\",\"alternateNo\":\"9876543210\","
						+ "\"beneficiaryRegID\":1001,\"providerServiceMapID\":1,\"createdBy\":\"worker42\","
						+ "\"is1097\":false}]", true))
				.andRespond(withSuccess(legacy(200), MediaType.APPLICATION_JSON));

		assertThat(client.send(TEXT, PHONE, 1001L, 1, "worker42", AUTH)).isTrue();
		server.verify();
		logs.assertNoneContain(PHONE, TEXT, "jwt.value", "session-key");
	}

	@Test
	@DisplayName("C1: refusal, server error, empty answer or time-out all mean not queued")
	void failuresMeanNotQueued() {
		expectTemplates(TEMPLATES);
		server.expect(requestTo("http://common/sms/sendSMS"))
				.andRespond(withSuccess(legacy(5000), MediaType.APPLICATION_JSON));
		expectTemplates(TEMPLATES);
		server.expect(requestTo("http://common/sms/sendSMS")).andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
		expectTemplates(TEMPLATES);
		server.expect(requestTo("http://common/sms/sendSMS")).andRespond(withSuccess("", MediaType.APPLICATION_JSON));
		expectTemplates(TEMPLATES);
		server.expect(requestTo("http://common/sms/sendSMS")).andRespond(withServerError());
		expectTemplates(TEMPLATES);
		server.expect(requestTo("http://common/sms/sendSMS")).andRespond(request -> {
			throw new SocketTimeoutException("Read timed out");
		});
		expectTemplates(TEMPLATES);
		server.expect(requestTo("http://common/sms/sendSMS")).andRespond(request -> {
			throw new IOException("network");
		});

		for (int i = 0; i < 6; i++) {
			assertThat(client.send(TEXT, PHONE, null, 1, "worker42", AUTH)).isFalse();
		}
		server.verify();
		logs.assertNoneContain(PHONE, TEXT);
	}

	@Test
	@DisplayName("No live template ending with 'Consent Message': nothing is sent, and the log says so")
	void missingTemplateSendsNothing() {
		expectTemplates("{\"statusCode\":200,\"data\":[{\"smsTemplateID\":76,"
				+ "\"smsTemplateName\":\"UAT Consent Message\",\"deleted\":true},"
				+ "{\"smsTemplateID\":78,\"smsTemplateName\":\"Consent OTP\",\"deleted\":false}]}");
		expectTemplates("{\"statusCode\":200,\"data\":[]}");
		expectTemplates(legacy(5000));

		for (int i = 0; i < 3; i++) {
			assertThat(client.send(TEXT, PHONE, 1001L, 1, "worker42", AUTH)).isFalse();
		}
		server.verify();
		assertThat(logs.messages())
				.anyMatch(m -> m.contains("no SMS template ending with 'Consent Message' for providerServiceMapID 1"));
		logs.assertNoneContain(PHONE, TEXT);
	}

	@Test
	@DisplayName("Templates call fails or there is no project: nothing is sent")
	void templatesUnavailableSendsNothing() {
		server.expect(requestTo("http://common/sms/getSMSTemplates")).andRespond(withServerError());
		server.expect(requestTo("http://common/sms/getSMSTemplates"))
				.andRespond(withSuccess("not json", MediaType.APPLICATION_JSON));

		assertThat(client.send(TEXT, PHONE, 1001L, 1, "worker42", AUTH)).isFalse();
		assertThat(client.send(TEXT, PHONE, 1001L, 1, "worker42", AUTH)).isFalse();
		assertThat(client.send(TEXT, PHONE, 1001L, null, "worker42", AUTH)).isFalse();
		server.verify();
	}

	@Test
	@DisplayName("Any server's prefix matches; the words elsewhere in the name do not")
	void consentTemplateNames() {
		assertThat(CommonApiSmsClient.isConsentTemplate("Consent Message")).isTrue();
		assertThat(CommonApiSmsClient.isConsentTemplate("UAT Consent Message")).isTrue();
		assertThat(CommonApiSmsClient.isConsentTemplate(" apl consent message ")).isTrue();
		assertThat(CommonApiSmsClient.isConsentTemplate("Consent Message reminder")).isFalse();
		assertThat(CommonApiSmsClient.isConsentTemplate("otp_consent")).isFalse();
		assertThat(CommonApiSmsClient.isConsentTemplate(null)).isFalse();
	}

	@Test
	void smsClientBeanUsesItsOwnTimeout() {
		assertThat(new CommonApiClientConfig().commonApiSmsRestClient(TestFixtures.consentProperties())).isNotNull();
	}
}
