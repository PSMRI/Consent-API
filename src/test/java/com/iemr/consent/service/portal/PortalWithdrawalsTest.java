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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.iemr.consent.support.TestFixtures;
import com.iemr.consent.data.consent.Consent;
import com.iemr.consent.data.consent.ConsentPurpose;
import com.iemr.consent.data.consent.PurposeStatus;
import com.iemr.consent.model.portal.PortalWithdrawalRequest;
import com.iemr.consent.model.portal.PublicConsentView;
import com.iemr.consent.model.principal.PurposeSelection;
import com.iemr.consent.model.principal.WithdrawalRequest;
import com.iemr.consent.repository.consent.ConsentPurposeRepository;
import com.iemr.consent.repository.consent.ConsentRepository;
import com.iemr.consent.service.principal.EffectiveStatus;
import com.iemr.consent.service.principal.PrincipalConsentService;
import com.iemr.consent.service.rights.RightsRequestService;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;
import com.iemr.consent.utils.idempotency.RequestHasher;

/** P4 withdrawal and today's purpose states for the beneficiary portal. */
class PortalWithdrawalsTest {

	private static final String ID = "26122212345";

	private static final Long BEN = 1001L;

	private static final Instant AT = Instant.parse("2026-12-22T05:30:00Z");

	private ConsentRepository consents;

	private ConsentPurposeRepository purposes;

	private EffectiveStatus effectiveStatus;

	private PrincipalConsentService principal;

	private PortalWithdrawals withdrawals;

	private RightsRequestService rights;

	@BeforeEach
	void setUp() {
		consents = mock(ConsentRepository.class);
		purposes = mock(ConsentPurposeRepository.class);
		effectiveStatus = mock(EffectiveStatus.class);
		principal = mock(PrincipalConsentService.class);
		RequestHasher hasher = new RequestHasher(TestFixtures.objectMapper());
		rights = mock(RightsRequestService.class);
		withdrawals = new PortalWithdrawals(consents, purposes, effectiveStatus, principal, hasher, rights);
		Consent consent = new Consent();
		consent.setConsentId(ID);
		consent.setBeneficiaryRegId(BEN);
		consent.setFacilityId(7);
		consent.setProviderServiceMapId(1714);
		consent.setServiceLine("MMU");
		consent.setCapturedAt(AT);
		when(consents.findById(ID)).thenReturn(Optional.of(consent));
		when(consents.findAllById(any())).thenReturn(List.of(consent));
		when(consents.findByCapturedByAndRequestKey(0L, "key")).thenReturn(Optional.empty());
		when(purposes.findByConsentIdOrderByConsentPurposeIdAsc(ID))
				.thenReturn(List.of(row("P-REG", 1), row("P-REM", 1)));
	}

	private ConsentPurpose row(String code, int version) {
		ConsentPurpose row = new ConsentPurpose();
		row.setConsentId(ID);
		row.setPurposeCode(code);
		row.setVersionNo(version);
		return row;
	}

	private void today(PurposeStatus reg, PurposeStatus rem, PurposeStatus other) {
		ConsentPurpose regRow = row("P-REG", 2);
		ConsentPurpose remRow = row("P-REM", 3);
		ConsentPurpose otherRow = row("P-TELE", 1);
		when(purposes.findByBeneficiaryRegIdAndCurrentTrue(BEN)).thenReturn(List.of(regRow, remRow, otherRow));
		when(effectiveStatus.of(regRow)).thenReturn(reg);
		when(effectiveStatus.of(remRow)).thenReturn(rem);
		when(effectiveStatus.of(otherRow)).thenReturn(other);
	}

	private WithdrawalRequest sent() {
		ArgumentCaptor<WithdrawalRequest> request = ArgumentCaptor.forClass(WithdrawalRequest.class);
		verify(principal).withdraw(eq(BEN), request.capture(), eq("key"), anyString(),
				eq(PortalWithdrawals.BENEFICIARY), eq("203.0.113.7"));
		return request.getValue();
	}

	@Test
	@DisplayName("ALL withdraws only this consent's purposes still granted, at today's versions")
	void allMeansThisConsentsGrantedPurposes() {
		today(PurposeStatus.GRANTED, PurposeStatus.DENIED, PurposeStatus.GRANTED);

		withdrawals.withdraw(ID, new PortalWithdrawalRequest(PurposeSelection.everything(), "NO_LONGER_NEEDED",
				"remarks"), "key", "203.0.113.7");

		WithdrawalRequest request = sent();
		assertThat(request.purposeCodes().all()).isFalse();
		assertThat(request.purposeCodes().codes()).containsExactly("P-REG");
		assertThat(request.versions()).containsExactlyEntriesOf(Map.of("P-REG", 2));
		assertThat(request.deviceId()).isEqualTo("beneficiary-portal");
		assertThat(request.facilityId()).isEqualTo(7);
		assertThat(request.providerServiceMapId()).isEqualTo(1714);
		assertThat(request.serviceLine()).isEqualTo("MMU");
		assertThat(request.reason()).isEqualTo("NO_LONGER_NEEDED");
		assertThat(request.remarks()).isEqualTo("remarks");
		assertThat(PortalWithdrawals.BENEFICIARY.userId()).isZero();
	}

	@Test
	@DisplayName("Chosen purposes must belong to this consent; the writer checks they are granted")
	void chosenPurposes() {
		today(PurposeStatus.GRANTED, PurposeStatus.GRANTED, PurposeStatus.GRANTED);

		withdrawals.withdraw(ID, new PortalWithdrawalRequest(PurposeSelection.of(List.of("P-REM")), null, null),
				"key", "203.0.113.7");
		assertThat(sent().versions()).containsExactlyEntriesOf(Map.of("P-REM", 3));

		assertCode(() -> withdrawals.withdraw(ID, new PortalWithdrawalRequest(
				PurposeSelection.of(List.of("P-TELE")), null, null), "key", "ip"), ErrorCode.VALIDATION_FAILED);
		assertCode(() -> withdrawals.withdraw(ID, new PortalWithdrawalRequest(PurposeSelection.of(List.of()), null,
				null), "key", "ip"), ErrorCode.VALIDATION_FAILED);
	}

	@Test
	@DisplayName("A purpose with no decision today is passed on without a version, for the writer to refuse")
	void noCurrentDecision() {
		when(purposes.findByBeneficiaryRegIdAndCurrentTrue(BEN)).thenReturn(List.of());

		withdrawals.withdraw(ID, new PortalWithdrawalRequest(PurposeSelection.of(List.of("P-REG")), null, null),
				"key", "203.0.113.7");
		assertThat(sent().versions()).isEmpty();
	}

	@Test
	@DisplayName("ALL with nothing granted is a conflict; an unknown consent is not found")
	void nothingToWithdraw() {
		today(PurposeStatus.WITHDRAWN, PurposeStatus.DENIED, PurposeStatus.GRANTED);
		PortalWithdrawalRequest all = new PortalWithdrawalRequest(PurposeSelection.everything(), null, null);

		assertCode(() -> withdrawals.withdraw(ID, all, "key", "ip"), ErrorCode.STATE_CONFLICT);
		when(consents.findById(ID)).thenReturn(Optional.empty());
		assertCode(() -> withdrawals.withdraw(ID, all, "key", "ip"), ErrorCode.NOT_FOUND);
		verify(principal, never()).withdraw(any(), any(), any(), any(), any(), any());
	}

	@Test
	@DisplayName("A replay of the same key and body changes nothing; another body with that key conflicts")
	void replay() {
		PortalWithdrawalRequest all = new PortalWithdrawalRequest(PurposeSelection.everything(), null, null);
		String hash = new RequestHasher(TestFixtures.objectMapper()).hash(Map.of("target", ID, "body", all));
		Consent stored = new Consent();
		stored.setRequestHash(hash);
		when(consents.findByCapturedByAndRequestKey(0L, "key")).thenReturn(Optional.of(stored));

		withdrawals.withdraw(ID, all, "key", "ip");
		assertCode(() -> withdrawals.withdraw(ID, new PortalWithdrawalRequest(PurposeSelection.everything(), "R",
				null), "key", "ip"), ErrorCode.STATE_CONFLICT);
		verify(principal, never()).withdraw(any(), any(), any(), any(), any(), any());
	}

	@Test
	@DisplayName("Today's state of each purpose, with when that decision was captured")
	void now() {
		today(PurposeStatus.WITHDRAWN, PurposeStatus.GRANTED, PurposeStatus.DENIED);

		Map<String, PublicConsentView.Now> now = withdrawals.now(BEN);

		assertThat(now).containsEntry("P-REG", new PublicConsentView.Now(PurposeStatus.WITHDRAWN, AT))
				.containsEntry("P-REM", new PublicConsentView.Now(PurposeStatus.GRANTED, AT)).hasSize(3);
	}

	@Test
	@DisplayName("P5 and P3: erasure requests go to the review queue; only erasure requests are listed")
	void erasureRequests() {
		withdrawals.requestErasure(ID, "please delete", "key", "ip");
		verify(rights).raiseFromPortal(ID, "please delete", "key", "ip");
		withdrawals.erasureRequests(BEN);
		verify(rights).forPatient(BEN, true);
	}

	private static void assertCode(Runnable call, ErrorCode code) {
		assertThatThrownBy(call::run).isInstanceOfSatisfying(ConsentApiException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(code));
	}
}
