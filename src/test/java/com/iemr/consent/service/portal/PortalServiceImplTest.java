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

package com.iemr.consent.service.portal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockito.ArgumentCaptor;

import com.iemr.consent.config.PortalProperties;
import com.iemr.consent.data.notify.ConsentNotification;
import com.iemr.consent.model.consent.ConsentDetail;
import com.iemr.consent.model.portal.PortalChallengeView;
import com.iemr.consent.model.portal.PortalErasureRequest;
import com.iemr.consent.model.portal.PortalTokenView;
import com.iemr.consent.model.portal.PortalWithdrawalRequest;
import com.iemr.consent.model.principal.PurposeSelection;
import com.iemr.consent.repository.consent.BeneficiaryName;
import com.iemr.consent.repository.consent.ConsentRepository;
import com.iemr.consent.repository.notify.ConsentNotificationRepository;
import com.iemr.consent.service.consent.ConsentDetailService;
import com.iemr.consent.service.otp.CommonApiOtpClient;
import com.iemr.consent.support.LogCapture;
import com.iemr.consent.support.TestFixtures;
import com.iemr.consent.utils.crypto.FieldEncryptor;
import com.iemr.consent.utils.crypto.Sha256;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;

/** Feature 020: the beneficiary portal's OTP and view token. */
class PortalServiceImplTest {

	private static final String ID = "26122212345";

	private static final String PHONE = "9876543210";

	private static final String IP = "203.0.113.7, 10.0.0.1";

	@RegisterExtension
	final LogCapture logs = new LogCapture();

	private final FieldEncryptor encryptor = new FieldEncryptor(TestFixtures.consentProperties());

	private ConsentNotificationRepository notifications;

	private CommonApiOtpClient otpClient;

	private PortalStore store;

	private ConsentDetailService details;

	private ConsentRepository consents;

	private PortalWithdrawals withdrawals;

	private PortalServiceImpl service;

	@BeforeEach
	void setUp() {
		notifications = mock(ConsentNotificationRepository.class);
		otpClient = mock(CommonApiOtpClient.class);
		store = mock(PortalStore.class);
		details = mock(ConsentDetailService.class);
		consents = mock(ConsentRepository.class);
		withdrawals = mock(PortalWithdrawals.class);
		when(store.count(anyString(), any())).thenReturn(1L);
		service = new PortalServiceImpl(notifications, encryptor, otpClient, store, details, PortalProperties.DEFAULTS,
				consents, withdrawals);
	}

	private void smsSentTo(String phone) {
		ConsentNotification row = new ConsentNotification();
		row.setConsentId(ID);
		row.setPhoneEncrypted(phone == null ? null : encryptor.encrypt(phone));
		when(notifications.findByConsentId(ID)).thenReturn(Optional.of(row));
	}

	private PortalChallenge savedChallenge() {
		ArgumentCaptor<PortalChallenge> saved = ArgumentCaptor.forClass(PortalChallenge.class);
		verify(store).saveChallenge(saved.capture(), eq(Duration.ofMinutes(10)));
		return saved.getValue();
	}

	private static void assertCode(Executable call, ErrorCode code) {
		assertThatThrownBy(call::execute).isInstanceOfSatisfying(ConsentApiException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(code));
	}

	@Test
	@DisplayName("P1: the SMS phone gets an OTP; the challenge keeps it encrypted")
	void matchingPhoneGetsAnOtp() {
		smsSentTo(PHONE);

		PortalChallengeView view = service.requestOtp(ID, PHONE, IP);

		verify(otpClient).sendAsService(PHONE);
		assertThat(view.expiresInSeconds()).isEqualTo(600);
		PortalChallenge challenge = savedChallenge();
		assertThat(challenge.challengeId()).isEqualTo(view.challengeId());
		assertThat(challenge.consentId()).isEqualTo(ID);
		assertThat(encryptor.decrypt(challenge.phoneEnc())).isEqualTo(PHONE);
		verify(store).count("send-ip:203.0.113.7", Duration.ofHours(1));
		verify(store).count("send-consent:" + ID, Duration.ofHours(1));
		logs.assertNoneContain(PHONE);
	}

	@Test
	@DisplayName("P1: another phone, no SMS phone or no SMS: no OTP, the same answer")
	void otherPhonesGetTheSameAnswerAndNoOtp() {
		smsSentTo("9123456789");
		assertThat(service.requestOtp(ID, PHONE, null).challengeId()).isNotBlank();
		smsSentTo(null);
		service.requestOtp(ID, PHONE, IP);
		when(notifications.findByConsentId(ID)).thenReturn(Optional.empty());
		service.requestOtp(ID, PHONE, IP);

		verify(otpClient, never()).sendAsService(anyString());
		verify(store).count("send-ip:unknown", Duration.ofHours(1));
		ArgumentCaptor<PortalChallenge> saved = ArgumentCaptor.forClass(PortalChallenge.class);
		verify(store, org.mockito.Mockito.times(3)).saveChallenge(saved.capture(), any());
		assertThat(saved.getAllValues()).allMatch(c -> c.phoneEnc() == null);
	}

	@Test
	@DisplayName("P1: a malformed consent ID or too many requests are refused")
	void refusals() {
		assertCode(() -> service.requestOtp("not-an-id", PHONE, IP), ErrorCode.VALIDATION_FAILED);
		when(store.count(anyString(), any())).thenReturn(21L);
		assertCode(() -> service.requestOtp(ID, PHONE, IP), ErrorCode.RATE_LIMITED);
		when(store.count(eq("send-ip:203.0.113.7"), any())).thenReturn(1L);
		when(store.count(eq("send-consent:" + ID), any())).thenReturn(4L);
		assertCode(() -> service.requestOtp(ID, PHONE, IP), ErrorCode.RATE_LIMITED);
		verify(otpClient, never()).sendAsService(anyString());
	}

	@Test
	@DisplayName("P2: a right code ends the challenge and gives a token kept only as its hash")
	void rightCodeGivesAToken() {
		when(store.findChallenge("c1"))
				.thenReturn(Optional.of(new PortalChallenge("c1", ID, encryptor.encrypt(PHONE), 0)));
		when(otpClient.validateAsService(PHONE, "123456")).thenReturn(true);

		PortalTokenView token = service.verify(ID, "c1", "123456", IP);

		assertThat(token.viewToken()).hasSize(43).matches("[A-Za-z0-9_-]+");
		assertThat(token.expiresInSeconds()).isEqualTo(900);
		assertThat(token.toString()).doesNotContain(token.viewToken());
		verify(store).deleteChallenge("c1");
		verify(store).saveToken(Sha256.hex(token.viewToken()), ID, Duration.ofMinutes(15));
		verify(store).count("verify-ip:203.0.113.7", Duration.ofHours(1));
	}

	@Test
	@DisplayName("P2: wrong code, unmatched phone, another consent's or a used-up challenge")
	void wrongCodes() {
		PortalChallenge real = new PortalChallenge("c1", ID, encryptor.encrypt(PHONE), 0);
		when(store.findChallenge("c1")).thenReturn(Optional.of(real));
		assertCode(() -> service.verify(ID, "c1", "000000", IP), ErrorCode.OTP_INVALID);
		verify(store).updateChallenge(real.failedAttempt());

		when(store.findChallenge("c2")).thenReturn(Optional.of(new PortalChallenge("c2", ID, null, 0)));
		assertCode(() -> service.verify(ID, "c2", "123456", IP), ErrorCode.OTP_INVALID);
		verify(otpClient, never()).validateAsService(eq(PHONE), eq("123456"));

		assertCode(() -> service.verify("26122200000", "c1", "123456", IP), ErrorCode.OTP_EXPIRED);
		assertCode(() -> service.verify(ID, "gone", "123456", IP), ErrorCode.OTP_EXPIRED);

		when(store.findChallenge("c3")).thenReturn(Optional.of(new PortalChallenge("c3", ID, "enc", 5)));
		assertCode(() -> service.verify(ID, "c3", "123456", IP), ErrorCode.RATE_LIMITED);

		when(store.count(eq("verify-ip:203.0.113.7"), any())).thenReturn(31L);
		assertCode(() -> service.verify(ID, "c1", "123456", IP), ErrorCode.RATE_LIMITED);
		verify(store, never()).saveToken(anyString(), anyString(), any());
		logs.assertNoneContain(PHONE, "123456");
	}

	@Test
	@DisplayName("P3: the token opens only its own consent")
	void viewNeedsTheTokenOfThatConsent() {
		when(store.tokenConsent(Sha256.hex("tok"))).thenReturn(Optional.of(ID));
		ConsentDetail detail = PortalFixtures.detail(ID);
		when(details.beneficiaryView(ID, "203.0.113.7")).thenReturn(detail);

		assertThat(service.view(ID, "tok", IP).consentId()).isEqualTo(ID);
		assertThat(service.view(ID, "tok", IP).beneficiaryName()).as("identity has no row yet").isNull();

		assertCode(() -> service.view("26122200000", "tok", IP), ErrorCode.UNAUTHENTICATED);
		assertCode(() -> service.view(ID, "other", IP), ErrorCode.UNAUTHENTICATED);
		assertCode(() -> service.view(ID, null, IP), ErrorCode.UNAUTHENTICATED);
		assertCode(() -> service.view(ID, " ", IP), ErrorCode.UNAUTHENTICATED);
		assertCode(() -> service.view("x", "tok", IP), ErrorCode.UNAUTHENTICATED);
		verify(details, times(2)).beneficiaryView(ID, "203.0.113.7");
	}

	@Test
	@DisplayName("P3: shows the beneficiary's full name from identity, blank parts left out")
	void viewShowsTheBeneficiaryName() {
		when(store.tokenConsent(Sha256.hex("tok"))).thenReturn(Optional.of(ID));
		ConsentDetail detail = PortalFixtures.detail(ID);
		when(details.beneficiaryView(ID, "203.0.113.7")).thenReturn(detail);
		when(consents.findBeneficiaryName(detail.beneficiaryRegId()))
				.thenReturn(Optional.of(name(" Ramesh ", null, "Kumar")))
				.thenReturn(Optional.of(name(" ", "", null)));

		assertThat(service.view(ID, "tok", IP).beneficiaryName()).isEqualTo("Ramesh Kumar");
		assertThat(service.view(ID, "tok", IP).beneficiaryName()).isNull();
		assertThat(name("A", "B", "C").fullName()).isEqualTo("A B C");
	}

	@Test
	@DisplayName("P4: the token of that consent withdraws, then the consent is shown again")
	void withdrawNeedsTheTokenOfThatConsent() {
		when(store.tokenConsent(Sha256.hex("tok"))).thenReturn(Optional.of(ID));
		ConsentDetail detail = PortalFixtures.detail(ID);
		when(details.beneficiaryView(ID, "203.0.113.7")).thenReturn(detail);
		PortalWithdrawalRequest body = new PortalWithdrawalRequest(PurposeSelection.everything(), null, null);

		assertThat(service.withdraw(ID, "tok", body, "key", IP).consentId()).isEqualTo(ID);
		verify(withdrawals).withdraw(ID, body, "key", "203.0.113.7");

		assertCode(() -> service.withdraw(ID, "other", body, "key", IP), ErrorCode.UNAUTHENTICATED);
		verify(withdrawals, times(1)).withdraw(any(), any(), any(), any());
	}

	@Test
	@DisplayName("P5: the token of that consent raises an erasure request")
	void erasureNeedsTheTokenOfThatConsent() {
		when(store.tokenConsent(Sha256.hex("tok"))).thenReturn(Optional.of(ID));

		service.requestErasure(ID, "tok", new PortalErasureRequest("delete"), "key", IP);
		verify(withdrawals).requestErasure(ID, "delete", "key", "203.0.113.7");
		assertCode(() -> service.requestErasure(ID, null, new PortalErasureRequest(null), "key", IP),
				ErrorCode.UNAUTHENTICATED);
	}

	private static BeneficiaryName name(String first, String middle, String last) {
		return new BeneficiaryName() {

			@Override
			public String getFirstName() {
				return first;
			}

			@Override
			public String getMiddleName() {
				return middle;
			}

			@Override
			public String getLastName() {
				return last;
			}
		};
	}

	@Test
	void firstIpOfAProxyChain() {
		assertThat(PortalServiceImpl.firstIp("1.2.3.4")).isEqualTo("1.2.3.4");
		assertThat(PortalServiceImpl.firstIp(" 1.2.3.4 , 5.6.7.8")).isEqualTo("1.2.3.4");
		assertThat(PortalServiceImpl.firstIp(null)).isEqualTo("unknown");
	}
}
