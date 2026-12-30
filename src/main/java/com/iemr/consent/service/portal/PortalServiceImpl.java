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

package com.iemr.consent.service.portal;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.iemr.consent.config.PortalProperties;
import com.iemr.consent.data.notify.ConsentNotification;
import com.iemr.consent.model.portal.PortalChallengeView;
import com.iemr.consent.model.portal.PortalTokenView;
import com.iemr.consent.model.portal.PublicConsentView;
import com.iemr.consent.model.consent.ConsentDetail;
import com.iemr.consent.model.portal.PortalErasureRequest;
import com.iemr.consent.model.portal.PortalWithdrawalRequest;
import com.iemr.consent.model.rights.RightsRequestView;
import com.iemr.consent.repository.consent.BeneficiaryName;
import com.iemr.consent.repository.consent.ConsentRepository;
import com.iemr.consent.repository.notify.ConsentNotificationRepository;
import com.iemr.consent.service.consent.ConsentDetailService;
import com.iemr.consent.service.consent.ConsentIds;
import com.iemr.consent.service.otp.CommonApiOtpClient;
import com.iemr.consent.utils.crypto.FieldEncryptor;
import com.iemr.consent.utils.crypto.Sha256;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;
import com.iemr.consent.utils.response.FieldErrorDetail;

/**
 * Beneficiary portal.
 * <ul>
 * <li>OTP request: the phone entered must be the one the consent SMS went to ({@code cm_consent_notification}). Only then is
 * an OTP sent, through Common-API with the shared service key. The answer is the same either way, so the page never
 * learns whether a phone matched. Limited per consent ID and per client IP.</li>
 * <li>OTP verification: wrong codes count against the challenge; after {@code max-attempts} it is locked. A right code ends the
 * challenge and returns a random view token; only its SHA-256 is kept, in Redis, for {@code view-token-minutes}.</li>
 * <li>Consent view: the token opens only its own consent, shown with the beneficiary's full name from identity (the reader
 * proved the phone the consent SMS went to). Every read is audited as {@code BENEFICIARY_VIEWED}.</li>
 * </ul>
 * Phones, codes and tokens are never logged.
 */
@Service
public class PortalServiceImpl implements PortalService {

	private static final Duration HOUR = Duration.ofHours(1);

	private static final int TOKEN_BYTES = 32;

	private final ConsentNotificationRepository notifications;

	private final FieldEncryptor encryptor;

	private final CommonApiOtpClient otpClient;

	private final PortalStore store;

	private final ConsentDetailService details;

	private final PortalProperties settings;

	private final ConsentRepository consents;

	private final PortalWithdrawals withdrawals;

	private final SecureRandom random = new SecureRandom();

	public PortalServiceImpl(ConsentNotificationRepository notifications, FieldEncryptor encryptor,
			CommonApiOtpClient otpClient, PortalStore store, ConsentDetailService details,
			PortalProperties settings, ConsentRepository consents, PortalWithdrawals withdrawals) {
		this.notifications = notifications;
		this.encryptor = encryptor;
		this.otpClient = otpClient;
		this.store = store;
		this.details = details;
		this.settings = settings;
		this.consents = consents;
		this.withdrawals = withdrawals;
	}

	@Override
	public PortalChallengeView requestOtp(String consentId, String phone, String clientIp) {
		String id = consentIdOf(consentId);
		limit("send-ip:" + firstIp(clientIp), settings.sendsPerIpPerHour());
		limit("send-consent:" + id, settings.sendsPerConsentPerHour());
		boolean matches = notifications.findByConsentId(id).map(ConsentNotification::getPhoneEncrypted)
				.filter(Objects::nonNull).map(encryptor::decrypt).filter(phone::equals).isPresent();
		if (matches) {
			otpClient.sendAsService(phone);
		}
		Duration ttl = Duration.ofMinutes(settings.challengeMinutes());
		String challengeId = UUID.randomUUID().toString();
		String phoneEnc = matches ? encryptor.encrypt(phone) : null;
		store.saveChallenge(new PortalChallenge(challengeId, id, phoneEnc, 0), ttl);
		return new PortalChallengeView(challengeId, ttl.toSeconds());
	}

	@Override
	public PortalTokenView verify(String consentId, String challengeId, String otp, String clientIp) {
		String id = consentIdOf(consentId);
		limit("verify-ip:" + firstIp(clientIp), settings.verifiesPerIpPerHour());
		PortalChallenge challenge = store.findChallenge(challengeId).filter(c -> c.consentId().equals(id))
				.orElseThrow(() -> new ConsentApiException(ErrorCode.OTP_EXPIRED));
		if (challenge.attempts() >= settings.maxAttempts()) {
			throw new ConsentApiException(ErrorCode.RATE_LIMITED);
		}
		boolean right = challenge.phoneEnc() != null
				&& otpClient.validateAsService(encryptor.decrypt(challenge.phoneEnc()), otp);
		if (!right) {
			store.updateChallenge(challenge.failedAttempt());
			throw new ConsentApiException(ErrorCode.OTP_INVALID);
		}
		store.deleteChallenge(challengeId);
		byte[] bytes = new byte[TOKEN_BYTES];
		random.nextBytes(bytes);
		String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
		Duration ttl = Duration.ofMinutes(settings.viewTokenMinutes());
		store.saveToken(Sha256.hex(token), id, ttl);
		return new PortalTokenView(token, ttl.toSeconds());
	}

	@Override
	public PublicConsentView view(String consentId, String viewToken, String clientIp) {
		String id = tokenConsent(consentId, viewToken);
		ConsentDetail detail = details.beneficiaryView(id, firstIp(clientIp));
		String name = consents.findBeneficiaryName(detail.beneficiaryRegId()).map(BeneficiaryName::fullName)
				.orElse(null);
		return PublicConsentView.from(detail, name, withdrawals.now(detail.beneficiaryRegId()),
				withdrawals.erasureRequests(detail.beneficiaryRegId()));
	}

	@Override
	public PublicConsentView withdraw(String consentId, String viewToken, PortalWithdrawalRequest body,
			String requestKey, String clientIp) {
		String id = tokenConsent(consentId, viewToken);
		withdrawals.withdraw(id, body, requestKey, firstIp(clientIp));
		return view(id, viewToken, clientIp);
	}

	@Override
	public RightsRequestView requestErasure(String consentId, String viewToken, PortalErasureRequest body,
			String requestKey, String clientIp) {
		String id = tokenConsent(consentId, viewToken);
		return withdrawals.requestErasure(id, body.remarks(), requestKey, firstIp(clientIp));
	}

	/** The consent the view token opens; {@code UNAUTHENTICATED} unless it is {@code consentId}. */
	private String tokenConsent(String consentId, String viewToken) {
		String id = ConsentIds.normalise(consentId);
		if (id == null || viewToken == null || viewToken.isBlank()
				|| !store.tokenConsent(Sha256.hex(viewToken)).filter(id::equals).isPresent()) {
			throw new ConsentApiException(ErrorCode.UNAUTHENTICATED);
		}
		return id;
	}

	private static String consentIdOf(String consentId) {
		String id = ConsentIds.normalise(consentId);
		if (id == null) {
			throw new ConsentApiException(ErrorCode.VALIDATION_FAILED, null, null,
					List.of(new FieldErrorDetail("consentId", "is not a consent ID")));
		}
		return id;
	}

	private void limit(String key, int max) {
		if (store.count(key, HOUR) > max) {
			throw new ConsentApiException(ErrorCode.RATE_LIMITED);
		}
	}

	/** The client's own address when a proxy chain is listed. */
	static String firstIp(String clientIp) {
		if (clientIp == null) {
			return "unknown";
		}
		int comma = clientIp.indexOf(',');
		return (comma < 0 ? clientIp : clientIp.substring(0, comma)).trim();
	}
}
