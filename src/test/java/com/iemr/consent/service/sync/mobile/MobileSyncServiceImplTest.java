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

package com.iemr.consent.service.sync.mobile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import com.iemr.consent.data.consent.Channel;
import com.iemr.consent.data.consent.Consent;
import com.iemr.consent.data.consent.ConsentMode;
import com.iemr.consent.data.consent.ConsentPurpose;
import com.iemr.consent.data.consent.Decision;
import com.iemr.consent.data.consent.GuardianVerification;
import com.iemr.consent.data.consent.PurposeStatus;
import com.iemr.consent.data.notice.NoticeContext;
import com.iemr.consent.data.notice.Purpose;
import com.iemr.consent.model.consent.SaveConsentRequest;
import com.iemr.consent.model.principal.ConsentEventView;
import com.iemr.consent.model.principal.CurrentDecisionView;
import com.iemr.consent.model.principal.PendingAction;
import com.iemr.consent.model.principal.PendingReason;
import com.iemr.consent.model.principal.PreferenceRequest;
import com.iemr.consent.model.principal.PurposeSelection;
import com.iemr.consent.model.principal.WithdrawalRequest;
import com.iemr.consent.model.sync.mobile.MobileGetAllRequest;
import com.iemr.consent.model.sync.mobile.MobilePatientConsents;
import com.iemr.consent.model.sync.mobile.MobileRowStatus;
import com.iemr.consent.model.sync.mobile.MobileRowType;
import com.iemr.consent.model.sync.mobile.MobileSyncRow;
import com.iemr.consent.model.sync.mobile.MobileSyncRowResult;
import com.iemr.consent.repository.consent.ConsentPurposeRepository;
import com.iemr.consent.repository.consent.ConsentRepository;
import com.iemr.consent.repository.notice.PurposeRepository;
import com.iemr.consent.service.consent.ConsentService;
import com.iemr.consent.service.principal.ConsentViewMapper;
import com.iemr.consent.service.principal.PendingActionService;
import com.iemr.consent.service.principal.PrincipalConsentService;
import com.iemr.consent.support.ConsentFixtures;
import com.iemr.consent.support.PrincipalFixtures;
import com.iemr.consent.support.TestFixtures;
import com.iemr.consent.utils.auth.AuthenticatedUser;
import com.iemr.consent.utils.auth.ClientType;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;
import com.iemr.consent.utils.idempotency.RequestHasher;
import com.iemr.consent.utils.response.FieldErrorDetail;

import jakarta.validation.Validation;

class MobileSyncServiceImplTest {

	private static final AuthenticatedUser ASHA = new AuthenticatedUser(42L, "asha42", ClientType.MOBILE);

	private static final long BEN = PrincipalFixtures.BEN;

	private static final Instant OFFLINE = TestFixtures.NOW.minusSeconds(3600);

	private static final String IP = "10.0.0.1";

	private ConsentService consentService;

	private PrincipalConsentService principalService;

	private ConsentRepository consents;

	private ConsentPurposeRepository decisions;

	private PurposeRepository purposes;

	private ConsentViewMapper mapper;

	private MobileConflictRule rule;

	private PendingActionService pending;

	private final RequestHasher hasher = new RequestHasher(TestFixtures.objectMapper());

	private MobileSyncServiceImpl service;

	@BeforeEach
	void setUp() {
		consentService = mock(ConsentService.class);
		principalService = mock(PrincipalConsentService.class);
		consents = mock(ConsentRepository.class);
		decisions = mock(ConsentPurposeRepository.class);
		purposes = mock(PurposeRepository.class);
		mapper = mock(ConsentViewMapper.class);
		rule = mock(MobileConflictRule.class);
		pending = mock(PendingActionService.class);
		service = new MobileSyncServiceImpl(consentService, principalService, consents, decisions, purposes, mapper,
				pending, rule, hasher, Validation.buildDefaultValidatorFactory().getValidator());
	}

	private static MobileSyncRow consentRow(UUID id, SaveConsentRequest consent) {
		return new MobileSyncRow(id, MobileRowType.CONSENT, null, null, consent, null, null);
	}

	private static MobileSyncRow preferenceRow(UUID id, Decision decision) {
		PreferenceRequest change = new PreferenceRequest(List.of("P-REM"), decision, Map.of("P-REM", 1),
				decision == Decision.GRANT ? UUID.randomUUID() : null, "tab-1", 5, 6, "MMU");
		return new MobileSyncRow(id, MobileRowType.PREFERENCE, BEN, OFFLINE, null, change, null);
	}

	private static MobileSyncRow withdrawalRow(UUID id, PurposeSelection codes) {
		WithdrawalRequest withdrawal = new WithdrawalRequest(codes, Map.of(), "tab-1", 5, 6, null,
				"PATIENT_REQUEST", "moved");
		return new MobileSyncRow(id, MobileRowType.WITHDRAWAL, BEN, OFFLINE, null, null, withdrawal);
	}

	private static Consent stored(String consentId, String requestHash) {
		Consent consent = PrincipalFixtures.event(consentId, TestFixtures.NOW);
		consent.setRequestHash(requestHash);
		return consent;
	}

	/** The row is new; after the write the event is found by its key. */
	private void savesAs(UUID id, String consentId) {
		when(consents.findByCapturedByAndRequestKey(42L, id.toString())).thenReturn(Optional.empty(),
				Optional.of(stored(consentId, "h")));
	}

	private MobileSyncRowResult one(MobileSyncRow row) {
		List<MobileSyncRowResult> results = service.saveAll(List.of(row), ASHA, IP, null);
		assertThat(results).hasSize(1);
		return results.get(0);
	}

	private static void rejected(MobileSyncRowResult result, ErrorCode code, String... fields) {
		assertThat(result.status()).isEqualTo(MobileRowStatus.REJECTED);
		assertThat(result.consentId()).isNull();
		assertThat(result.errorCode()).isEqualTo(code.name());
		if (fields.length > 0) {
			assertThat(result.details()).extracting(FieldErrorDetail::field).containsExactly(fields);
		}
	}

	@Test
	@DisplayName("A consent row is saved through the consent save service as field capture under FLW, after the conflict check")
	void consentRowIsSavedAsFlw() {
		UUID id = UUID.randomUUID();
		MobileSyncRow row = consentRow(id, ConsentFixtures.request().build());
		savesAs(id, "26120700001");

		assertThat(one(row)).isEqualTo(MobileSyncRowResult.saved(id, "26120700001"));

		ArgumentCaptor<SaveConsentRequest> sent = ArgumentCaptor.forClass(SaveConsentRequest.class);
		verify(consentService).save(sent.capture(), eq(id.toString()), eq(hasher.hash(row)), eq(ASHA), eq(IP),
				isNull());
		assertThat(sent.getValue().channel()).isEqualTo(Channel.FACILITY);
		assertThat(sent.getValue().serviceLine()).isEqualTo(MobileSyncServiceImpl.SERVICE_LINE);
		assertThat(sent.getValue()).usingRecursiveComparison().ignoringFields("serviceLine")
				.isEqualTo(row.consent());
		verify(rule).check(BEN, Set.of("P-REG", "P-REM"), TestFixtures.NOW, false);
	}

	@Test
	@DisplayName("A resent row is DUPLICATE and saves nothing; the same key with another body is refused")
	void resentRows() {
		UUID id = UUID.randomUUID();
		MobileSyncRow row = consentRow(id, ConsentFixtures.request().build());
		when(consents.findByCapturedByAndRequestKey(42L, id.toString()))
				.thenReturn(Optional.of(stored("26120700001", hasher.hash(row))));

		assertThat(one(row)).isEqualTo(MobileSyncRowResult.duplicate(id, "26120700001"));

		MobileSyncRow changed = consentRow(id, ConsentFixtures.request().decisions(Decision.GRANT, Decision.DENY)
				.build());
		rejected(one(changed), ErrorCode.STATE_CONFLICT);
		verifyNoInteractions(consentService, rule);
	}

	@Test
	@DisplayName("Invalid rows are refused one by one with their fields; nothing is written for them")
	void invalidRows() {
		rejected(one(new MobileSyncRow(null, null, null, null, null, null, null)), ErrorCode.VALIDATION_FAILED,
				"localId", "type");
		UUID id = UUID.randomUUID();
		rejected(one(new MobileSyncRow(id, MobileRowType.CONSENT, null, null, null, null, null)),
				ErrorCode.VALIDATION_FAILED, "bodyMatchingType");
		rejected(one(consentRow(id, ConsentFixtures.request().beneficiary(null).build())),
				ErrorCode.VALIDATION_FAILED, "consent.beneficiaryRegId");
		MobileSyncRow noTarget = preferenceRow(id, Decision.DENY);
		rejected(one(new MobileSyncRow(id, MobileRowType.PREFERENCE, null, OFFLINE, null, noTarget.preference(),
				null)), ErrorCode.VALIDATION_FAILED, "changeTargetPresent");
		rejected(one(new MobileSyncRow(id, MobileRowType.WITHDRAWAL, BEN, null, null, noTarget.preference(), null)),
				ErrorCode.VALIDATION_FAILED, "bodyMatchingType", "changeTargetPresent");
		verifyNoInteractions(consentService, principalService, rule, consents);
	}

	@Test
	@DisplayName("OTP cannot be verified offline: OTP mode, OTP guardian verification and turning a purpose on")
	void otpIsRefusedOffline() {
		UUID id = UUID.randomUUID();
		rejected(one(consentRow(id, ConsentFixtures.request().mode(ConsentMode.OTP).build())),
				ErrorCode.VALIDATION_FAILED, "consent.mode");
		rejected(one(consentRow(id, ConsentFixtures.request().party(
				com.iemr.consent.data.consent.ConsentingParty.GUARDIAN)
				.guardian(ConsentFixtures.guardianOtp(UUID.randomUUID())).build())), ErrorCode.VALIDATION_FAILED,
				"consent.guardian.verification");
		rejected(one(preferenceRow(id, Decision.GRANT)), ErrorCode.VALIDATION_FAILED, "preference.decision");
		verifyNoInteractions(consentService, principalService, rule);
	}

	@Test
	@DisplayName("Guardian consent verified by ID or a witness is allowed offline")
	void guardianWithoutOtpIsAllowed() {
		UUID id = UUID.randomUUID();
		savesAs(id, "26120700002");
		MobileSyncRow row = consentRow(id, ConsentFixtures.request()
				.party(com.iemr.consent.data.consent.ConsentingParty.GUARDIAN)
				.guardian(ConsentFixtures.guardianFallback(GuardianVerification.ID_SIGHTED, "Asha Worker")).build());

		assertThat(one(row).status()).isEqualTo(MobileRowStatus.SAVED);
	}

	@Test
	@DisplayName("Turning a purpose off is saved at the device time under FLW, against the versions the conflict rule allows")
	void preferenceRowIsSaved() {
		UUID id = UUID.randomUUID();
		savesAs(id, "26120700003");
		when(rule.check(BEN, List.of("P-REM"), OFFLINE, true)).thenReturn(Map.of("P-REM", 4));
		MobileSyncRow row = preferenceRow(id, Decision.DENY);

		assertThat(one(row)).isEqualTo(MobileSyncRowResult.saved(id, "26120700003"));

		verify(principalService).changePreference(BEN, new PreferenceRequest(List.of("P-REM"), Decision.DENY,
				Map.of("P-REM", 4), null, "tab-1", 5, 6, "FLW", OFFLINE), id.toString(), hasher.hash(row), ASHA, IP);
	}

	@Test
	@DisplayName("A withdrawal of ALL or of named purposes is saved at the device time under FLW")
	void withdrawalRowsAreSaved() {
		UUID all = UUID.randomUUID();
		savesAs(all, "26120700004");
		when(rule.check(BEN, null, OFFLINE, true)).thenReturn(Map.of("P-REG", 2, "P-REM", 3));
		MobileSyncRow allRow = withdrawalRow(all, PurposeSelection.everything());

		assertThat(one(allRow).consentId()).isEqualTo("26120700004");
		verify(principalService).withdraw(BEN, new WithdrawalRequest(PurposeSelection.everything(),
				Map.of("P-REG", 2, "P-REM", 3), "tab-1", 5, 6, "FLW", "PATIENT_REQUEST", "moved", OFFLINE),
				all.toString(), hasher.hash(allRow), ASHA, IP);

		UUID named = UUID.randomUUID();
		savesAs(named, "26120700005");
		assertThat(one(withdrawalRow(named, PurposeSelection.of(List.of("P-REM")))).status())
				.isEqualTo(MobileRowStatus.SAVED);
		verify(rule).check(BEN, List.of("P-REM"), OFFLINE, true);
	}

	@Test
	@DisplayName("A refusal from the conflict rule or the reused services is that row's answer only")
	void refusalsStayOnTheirRow() {
		UUID stale = UUID.randomUUID();
		UUID fine = UUID.randomUUID();
		UUID broken = UUID.randomUUID();
		UUID lost = UUID.randomUUID();
		when(consents.findByCapturedByAndRequestKey(eq(42L), any())).thenReturn(Optional.empty());
		savesAs(fine, "26120700006");
		when(rule.check(eq(BEN), any(), eq(OFFLINE), eq(true)))
				.thenThrow(new ConsentApiException(ErrorCode.STALE_VERSION, "newer", "P-REM", null));
		doThrow(new IllegalStateException("db down")).when(consentService)
				.save(argThat(c -> c.deviceId().equals("dev-broken")), eq(broken.toString()), any(), any(), any(),
						any());

		List<MobileSyncRowResult> results = service.saveAll(List.of(preferenceRow(stale, Decision.DENY),
				consentRow(fine, ConsentFixtures.request().build()),
				consentRow(broken, withDevice(ConsentFixtures.request().build(), "dev-broken")),
				consentRow(lost, ConsentFixtures.request().build())), ASHA, IP, null);

		assertThat(results).extracting(MobileSyncRowResult::localId).containsExactly(stale, fine, broken, lost);
		assertThat(results.get(0)).isEqualTo(new MobileSyncRowResult(stale, MobileRowStatus.REJECTED, null,
				"STALE_VERSION", "newer", "P-REM", null));
		assertThat(results.get(1).status()).isEqualTo(MobileRowStatus.SAVED);
		rejected(results.get(2), ErrorCode.INTERNAL_ERROR);
		rejected(results.get(3), ErrorCode.INTERNAL_ERROR);
		verify(principalService, never()).changePreference(any(), any(), any(), any(), any(), any());
	}

	private static SaveConsentRequest withDevice(SaveConsentRequest c, String deviceId) {
		return new SaveConsentRequest(c.beneficiaryRegId(), c.eventType(), c.consentingParty(), c.noticeVersionId(),
				c.languageCode(), c.textHash(), c.channel(), c.mode(), c.capturedBy(), c.providerServiceMapId(),
				c.facilityId(), c.servicePointId(), c.serviceLine(), deviceId, c.capturedAt(), c.decisions(),
				c.evidenceIds(), c.proof(), c.guardian(), c.projectId(), c.configVersion(), c.declaration(),
				c.notifyRequest(), c.audioPlaybacks());
	}

	@Test
	@DisplayName("Rows are applied in capture-time order and answered in the order sent")
	void rowsAreAppliedOldestFirst() {
		UUID later = UUID.randomUUID();
		UUID earlier = UUID.randomUUID();
		savesAs(later, "later");
		savesAs(earlier, "earlier");
		MobileSyncRow laterRow = consentRow(later, ConsentFixtures.request().capturedAt(TestFixtures.NOW).build());
		MobileSyncRow earlierRow = consentRow(earlier, ConsentFixtures.request().capturedAt(OFFLINE).build());

		List<MobileSyncRowResult> results = service.saveAll(List.of(laterRow,
				new MobileSyncRow(null, null, null, null, null, null, null), earlierRow), ASHA, IP, null);

		assertThat(results).extracting(MobileSyncRowResult::consentId).containsExactly("later", null, "earlier");
		InOrder order = inOrder(consentService);
		order.verify(consentService).save(any(), eq(earlier.toString()), any(), any(), any(), any());
		order.verify(consentService).save(any(), eq(later.toString()), any(), any(), any(), any());
	}

	private static MobileGetAllRequest window(Integer ashaId) {
		return new MobileGetAllRequest(ashaId, Timestamp.from(OFFLINE), Timestamp.from(TestFixtures.NOW), null);
	}

	@Test
	@DisplayName("getAll: another user's ashaId is refused")
	void getAllRefusesAnotherUser() {
		assertThatThrownBy(() -> service.getAll(window(7), ASHA)).isInstanceOf(ConsentApiException.class)
				.extracting("errorCode").isEqualTo(ErrorCode.ACCESS_DENIED);
		verifyNoInteractions(consents);
	}

	@Test
	@DisplayName("getAll: nothing created in the window gives an empty list")
	void getAllEmpty() {
		assertThat(service.getAll(window(42), ASHA)).isEmpty();
		verify(consents).findChangesForPatientsOf("asha42", OFFLINE, TestFixtures.NOW);
		verifyNoInteractions(decisions, mapper, pending);
	}

	@Test
	@DisplayName("getAll: changes to the user's patients in the window, with current decisions and pending actions")
	void getAllGroupsByPatient() {
		Consent first = PrincipalFixtures.event("c-1", OFFLINE);
		Consent other = PrincipalFixtures.event("c-2", OFFLINE);
		other.setBeneficiaryRegId(2002L);
		Consent second = PrincipalFixtures.event("c-3", TestFixtures.NOW);
		when(consents.findChangesForPatientsOf("asha42", OFFLINE, TestFixtures.NOW))
				.thenReturn(List.of(first, other, second));
		List<ConsentPurpose> outcomes = List.of(PrincipalFixtures.row("c-1", "P-REG", PurposeStatus.GRANTED, 1,
				null));
		when(decisions.findByConsentIdInOrderByConsentPurposeIdAsc(List.of("c-1", "c-2", "c-3"))).thenReturn(outcomes);
		ConsentPurpose current = PrincipalFixtures.row("c-3", "P-REG", PurposeStatus.GRANTED, 2, null);
		when(decisions.findByBeneficiaryRegIdInAndCurrentTrue(Set.of(BEN, 2002L))).thenReturn(List.of(current));
		Purpose reg = ConsentFixtures.purpose("P-REG", true, null, 1);
		when(purposes.findByPurposeCodeInAndActiveTrueAndDeletedFalse(List.of("P-REG"))).thenReturn(List.of(reg));
		List<CurrentDecisionView> views = List.of(new CurrentDecisionView("P-REG", "Registration", true, false,
				PurposeStatus.GRANTED, null, 2));
		when(mapper.current(List.of(current), Map.of("P-REG", reg))).thenReturn(views);
		List<ConsentEventView> history = List.of(mock(ConsentEventView.class));
		when(mapper.history(List.of(first, second), outcomes)).thenReturn(history);

		List<PendingAction> missing = List.of(new PendingAction(PendingReason.CONSENT_MISSING, List.of("P-REM"),
				null));
		when(pending.pendingFor(Set.of(BEN, 2002L), NoticeContext.REGISTRATION, 9, "FLW"))
				.thenReturn(Map.of(BEN, List.of(), 2002L, missing));

		List<MobilePatientConsents> result = service.getAll(new MobileGetAllRequest(null, Timestamp.from(OFFLINE),
				Timestamp.from(TestFixtures.NOW), 9), ASHA);

		assertThat(result).extracting(MobilePatientConsents::beneficiaryRegId).containsExactly(BEN, 2002L);
		assertThat(result.get(0).current()).isEqualTo(views);
		assertThat(result.get(0).events()).isEqualTo(history);
		assertThat(result.get(0).pendingActions()).isEmpty();
		assertThat(result.get(1).pendingActions()).isEqualTo(missing);
		verify(mapper).current(List.of(), Map.of("P-REG", reg));
		verify(mapper).history(List.of(other), outcomes);
	}
}
