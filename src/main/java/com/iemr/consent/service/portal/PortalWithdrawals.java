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

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.iemr.consent.data.consent.Consent;
import com.iemr.consent.data.consent.ConsentPurpose;
import com.iemr.consent.data.consent.PurposeStatus;
import com.iemr.consent.model.portal.PortalWithdrawalRequest;
import com.iemr.consent.model.portal.PublicConsentView;
import com.iemr.consent.model.principal.PurposeSelection;
import com.iemr.consent.model.principal.WithdrawalRequest;
import com.iemr.consent.model.rights.RightsRequestView;
import com.iemr.consent.repository.consent.ConsentPurposeRepository;
import com.iemr.consent.repository.consent.ConsentRepository;
import com.iemr.consent.service.principal.EffectiveStatus;
import com.iemr.consent.service.principal.PrincipalConsentService;
import com.iemr.consent.service.rights.RightsRequestService;
import com.iemr.consent.utils.auth.AuthenticatedUser;
import com.iemr.consent.utils.auth.ClientType;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;
import com.iemr.consent.utils.idempotency.RequestHasher;
import com.iemr.consent.utils.response.FieldErrorDetail;

/**
 * The beneficiary's own withdrawal from the portal (P4, feature 020) and the state of each purpose today (P3).
 *
 * <p>A withdrawal is recorded exactly as API 11 records one, through {@link PrincipalConsentService#withdraw}: a
 * WITHDRAWAL event, each purpose WITHDRAWN at once, access grants for it revoked, audited. Nothing is deleted: the
 * consent and its history stay as proof (proposal: rows are never deleted; erasure is a separate rights request).
 * Only the purposes of the consent in the SMS can be withdrawn here; {@code ALL} means those still granted.</p>
 *
 * <p>P5 passes the beneficiary's erasure request to the review queue (feature 021).</p>
 *
 * <p>The beneficiary has no AMRIT user, so the event is captured by {@link #BENEFICIARY} (user ID 0, device
 * {@code beneficiary-portal}); the {@code Idempotency-Key} is unique for that user.</p>
 */
@Component
public class PortalWithdrawals {

	/** The beneficiary acting on the portal: user ID 0 is never an AMRIT user. */
	static final AuthenticatedUser BENEFICIARY = new AuthenticatedUser(0L, "beneficiary-portal", ClientType.WEB);

	static final String DEVICE = "beneficiary-portal";

	private final ConsentRepository consents;

	private final ConsentPurposeRepository purposes;

	private final EffectiveStatus effectiveStatus;

	private final PrincipalConsentService principal;

	private final RequestHasher hasher;

	private final RightsRequestService rights;

	public PortalWithdrawals(ConsentRepository consents, ConsentPurposeRepository purposes,
			EffectiveStatus effectiveStatus, PrincipalConsentService principal, RequestHasher hasher,
			RightsRequestService rights) {
		this.consents = consents;
		this.purposes = purposes;
		this.effectiveStatus = effectiveStatus;
		this.principal = principal;
		this.hasher = hasher;
		this.rights = rights;
	}

	/** Each purpose of the patient as it stands today: status and when that decision was captured. */
	public Map<String, PublicConsentView.Now> now(Long benRegId) {
		List<ConsentPurpose> rows = purposes.findByBeneficiaryRegIdAndCurrentTrue(benRegId);
		Map<String, Instant> capturedAt = consents
				.findAllById(rows.stream().map(ConsentPurpose::getConsentId).distinct().toList()).stream()
				.collect(Collectors.toMap(Consent::getConsentId, Consent::getCapturedAt));
		Map<String, PublicConsentView.Now> now = new HashMap<>();
		for (ConsentPurpose row : rows) {
			now.put(row.getPurposeCode(),
					new PublicConsentView.Now(effectiveStatus.of(row), capturedAt.get(row.getConsentId())));
		}
		return now;
	}

	/** P5: the beneficiary asks for erasure of their data; reviewed by the admin / grievance officer. */
	public RightsRequestView requestErasure(String consentId, String remarks, String requestKey, String sourceIp) {
		return rights.raiseFromPortal(consentId, remarks, requestKey, sourceIp);
	}

	/** The patient's erasure requests (withdrawal reviews are internal), for P3. */
	public List<RightsRequestView> erasureRequests(Long benRegId) {
		return rights.forPatient(benRegId, true);
	}

	/** P4: withdraws the purposes asked for; a replay of the same key and body changes nothing. */
	public void withdraw(String consentId, PortalWithdrawalRequest body, String requestKey, String sourceIp) {
		String requestHash = hasher.hash(Map.of("target", consentId, "body", body));
		Consent replay = consents.findByCapturedByAndRequestKey(BENEFICIARY.userId(), requestKey).orElse(null);
		if (replay != null) {
			if (!replay.getRequestHash().equals(requestHash)) {
				throw new ConsentApiException(ErrorCode.STATE_CONFLICT);
			}
			return;
		}
		Consent consent = consents.findById(consentId)
				.orElseThrow(() -> new ConsentApiException(ErrorCode.NOT_FOUND));
		Long benRegId = consent.getBeneficiaryRegId();
		Set<String> shown = purposes.findByConsentIdOrderByConsentPurposeIdAsc(consentId).stream()
				.map(ConsentPurpose::getPurposeCode).collect(Collectors.toCollection(TreeSet::new));
		Map<String, ConsentPurpose> current = purposes.findByBeneficiaryRegIdAndCurrentTrue(benRegId).stream()
				.filter(row -> shown.contains(row.getPurposeCode()))
				.collect(Collectors.toMap(ConsentPurpose::getPurposeCode, row -> row, (a, b) -> a));
		Set<String> codes = body.purposeCodes().all() ? granted(current) : asked(body.purposeCodes(), shown);
		Map<String, Integer> versions = new HashMap<>();
		codes.stream().filter(current::containsKey)
				.forEach(code -> versions.put(code, current.get(code).getVersionNo()));
		WithdrawalRequest request = new WithdrawalRequest(PurposeSelection.of(List.copyOf(codes)), versions, DEVICE,
				consent.getFacilityId(), consent.getProviderServiceMapId(), consent.getServiceLine(), body.reason(),
				body.remarks(), null);
		principal.withdraw(benRegId, request, requestKey, requestHash, BENEFICIARY, sourceIp);
	}

	private Set<String> granted(Map<String, ConsentPurpose> current) {
		Set<String> codes = current.values().stream().filter(row -> effectiveStatus.of(row) == PurposeStatus.GRANTED)
				.map(ConsentPurpose::getPurposeCode).collect(Collectors.toCollection(TreeSet::new));
		if (codes.isEmpty()) {
			throw new ConsentApiException(ErrorCode.STATE_CONFLICT, "Nothing can be withdrawn", null, null);
		}
		return codes;
	}

	private static Set<String> asked(PurposeSelection selection, Set<String> shown) {
		Set<String> codes = new TreeSet<>(selection.codes());
		if (codes.isEmpty() || !shown.containsAll(codes)) {
			throw new ConsentApiException(ErrorCode.VALIDATION_FAILED, null, null,
					List.of(new FieldErrorDetail("purposeCodes", "must be ALL or purposes of this consent")));
		}
		return codes;
	}
}
