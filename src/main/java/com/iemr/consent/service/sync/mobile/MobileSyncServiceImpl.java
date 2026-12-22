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

package com.iemr.consent.service.sync.mobile;

import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.iemr.consent.data.consent.Channel;
import com.iemr.consent.data.consent.Consent;
import com.iemr.consent.data.consent.ConsentMode;
import com.iemr.consent.data.consent.ConsentPurpose;
import com.iemr.consent.data.consent.Decision;
import com.iemr.consent.data.consent.GuardianVerification;
import com.iemr.consent.data.notice.NoticeContext;
import com.iemr.consent.data.notice.Purpose;
import com.iemr.consent.model.consent.DecisionItem;
import com.iemr.consent.model.consent.SaveConsentRequest;
import com.iemr.consent.model.principal.PendingAction;
import com.iemr.consent.model.principal.PreferenceRequest;
import com.iemr.consent.model.principal.WithdrawalRequest;
import com.iemr.consent.model.sync.mobile.MobileGetAllRequest;
import com.iemr.consent.model.sync.mobile.MobilePatientConsents;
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
import com.iemr.consent.utils.auth.AuthenticatedUser;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;
import com.iemr.consent.utils.http.ForwardedAuth;
import com.iemr.consent.utils.idempotency.RequestHasher;
import com.iemr.consent.utils.response.FieldErrorDetail;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

/**
 * Feature 012. Each upsync row is validated and written on its own (its own transaction, inside the reused
 * services), so one refused row never stops the others. Nothing here writes a table directly: consents go through
 * {@link ConsentService}, preference changes and withdrawals through {@link PrincipalConsentService}. The mobile
 * layer adds only what offline capture needs: the FLW service line, the OTP refusal, the row's {@code localId} as
 * its idempotency key and the offline conflict rule ({@link MobileConflictRule}).
 */
@Service
public class MobileSyncServiceImpl implements MobileSyncService {

	/** The service line every mobile row is saved under (constitution 1.3.0). */
	static final String SERVICE_LINE = "FLW";

	static final String OTP_OFFLINE = "OTP is not allowed in mobile sync";

	static final String GRANT_OFFLINE = "turning a purpose on needs OTP and is not allowed in mobile sync";

	private static final Logger LOGGER = LoggerFactory.getLogger(MobileSyncServiceImpl.class);

	private final ConsentService consentService;

	private final PrincipalConsentService principalService;

	private final ConsentRepository consentRepository;

	private final ConsentPurposeRepository purposeRepository;

	private final PurposeRepository purposes;

	private final ConsentViewMapper mapper;

	private final PendingActionService pendingActionService;

	private final MobileConflictRule conflictRule;

	private final RequestHasher hasher;

	private final Validator validator;

	public MobileSyncServiceImpl(ConsentService consentService, PrincipalConsentService principalService,
			ConsentRepository consentRepository, ConsentPurposeRepository purposeRepository,
			PurposeRepository purposes, ConsentViewMapper mapper, PendingActionService pendingActionService,
			MobileConflictRule conflictRule, RequestHasher hasher, Validator validator) {
		this.consentService = consentService;
		this.principalService = principalService;
		this.consentRepository = consentRepository;
		this.purposeRepository = purposeRepository;
		this.purposes = purposes;
		this.mapper = mapper;
		this.pendingActionService = pendingActionService;
		this.conflictRule = conflictRule;
		this.hasher = hasher;
		this.validator = validator;
	}

	@Override
	public List<MobileSyncRowResult> saveAll(List<MobileSyncRow> rows, AuthenticatedUser user, String sourceIp,
			ForwardedAuth auth) {
		Map<MobileSyncRow, MobileSyncRowResult> results = new IdentityHashMap<>();
		rows.stream().sorted(Comparator.comparing(MobileSyncRow::captureTime,
				Comparator.nullsFirst(Comparator.naturalOrder())))
				.forEach(row -> results.put(row, saveOne(row, user, sourceIp, auth)));
		return rows.stream().map(results::get).toList();
	}

	private MobileSyncRowResult saveOne(MobileSyncRow row, AuthenticatedUser user, String sourceIp,
			ForwardedAuth auth) {
		try {
			validate(row);
			String key = row.localId().toString();
			String hash = hasher.hash(row);
			Consent existing = consentRepository.findByCapturedByAndRequestKey(user.userId(), key).orElse(null);
			if (existing != null) {
				if (!existing.getRequestHash().equals(hash)) {
					throw new ConsentApiException(ErrorCode.STATE_CONFLICT);
				}
				return MobileSyncRowResult.duplicate(row.localId(), existing.getConsentId());
			}
			write(row, key, hash, user, sourceIp, auth);
			Consent saved = consentRepository.findByCapturedByAndRequestKey(user.userId(), key)
					.orElseThrow(() -> new ConsentApiException(ErrorCode.INTERNAL_ERROR));
			return MobileSyncRowResult.saved(row.localId(), saved.getConsentId());
		} catch (ConsentApiException e) {
			return MobileSyncRowResult.rejected(row.localId(), e);
		} catch (RuntimeException e) {
			LOGGER.error("Mobile consent sync row {} failed", row.localId(), e);
			return MobileSyncRowResult.rejected(row.localId(), new ConsentApiException(ErrorCode.INTERNAL_ERROR));
		}
	}

	/** Bean validation of the row and its body, then the offline refusals (OTP cannot be verified offline). */
	private void validate(MobileSyncRow row) {
		List<FieldErrorDetail> details = validator.validate(row).stream()
				.map(MobileSyncServiceImpl::detail)
				.sorted(Comparator.comparing(FieldErrorDetail::field))
				.collect(Collectors.toList());
		if (details.isEmpty()) {
			details.addAll(offlineRefusals(row));
		}
		if (!details.isEmpty()) {
			throw new ConsentApiException(ErrorCode.VALIDATION_FAILED, null, null, details);
		}
	}

	private static FieldErrorDetail detail(ConstraintViolation<MobileSyncRow> violation) {
		return new FieldErrorDetail(violation.getPropertyPath().toString(), violation.getMessage());
	}

	private static List<FieldErrorDetail> offlineRefusals(MobileSyncRow row) {
		return switch (row.type()) {
			case CONSENT -> consentRefusals(row.consent());
			case PREFERENCE -> row.preference().decision() == Decision.GRANT
					? List.of(new FieldErrorDetail("preference.decision", GRANT_OFFLINE))
					: List.of();
			case WITHDRAWAL -> List.of();
		};
	}

	private static List<FieldErrorDetail> consentRefusals(SaveConsentRequest consent) {
		if (consent.mode() == ConsentMode.OTP) {
			return List.of(new FieldErrorDetail("consent.mode", OTP_OFFLINE));
		}
		if (consent.guardian() != null && consent.guardian().verification() == GuardianVerification.OTP) {
			return List.of(new FieldErrorDetail("consent.guardian.verification", OTP_OFFLINE));
		}
		return List.of();
	}

	private void write(MobileSyncRow row, String key, String hash, AuthenticatedUser user, String sourceIp,
			ForwardedAuth auth) {
		if (row.type() == MobileRowType.CONSENT) {
			SaveConsentRequest consent = forFlw(row.consent());
			Set<String> codes = consent.decisions().stream().map(DecisionItem::purposeCode)
					.collect(Collectors.toSet());
			conflictRule.check(consent.beneficiaryRegId(), codes, consent.capturedAt(), false);
			consentService.save(consent, key, hash, user, sourceIp, auth);
		} else if (row.type() == MobileRowType.PREFERENCE) {
			PreferenceRequest change = row.preference();
			Map<String, Integer> versions = conflictRule.check(row.beneficiaryRegId(), change.purposeCodes(),
					row.capturedAt(), true);
			principalService.changePreference(row.beneficiaryRegId(), new PreferenceRequest(change.purposeCodes(),
					change.decision(), versions, change.otpChallengeId(), change.deviceId(), change.facilityId(),
					change.providerServiceMapId(), SERVICE_LINE, row.capturedAt()), key, hash, user, sourceIp);
		} else {
			WithdrawalRequest withdrawal = row.withdrawal();
			Collection<String> codes = withdrawal.purposeCodes().all() ? null : withdrawal.purposeCodes().codes();
			Map<String, Integer> versions = conflictRule.check(row.beneficiaryRegId(), codes, row.capturedAt(),
					true);
			principalService.withdraw(row.beneficiaryRegId(), new WithdrawalRequest(withdrawal.purposeCodes(),
					versions, withdrawal.deviceId(), withdrawal.facilityId(), withdrawal.providerServiceMapId(),
					SERVICE_LINE, withdrawal.reason(), withdrawal.remarks(), row.capturedAt()), key, hash, user,
					sourceIp);
		}
	}

	/** The consent as sent, recorded as field capture under the FLW service line. */
	private static SaveConsentRequest forFlw(SaveConsentRequest c) {
		return new SaveConsentRequest(c.beneficiaryRegId(), c.eventType(), c.consentingParty(), c.noticeVersionId(),
				c.languageCode(), c.textHash(), Channel.FACILITY, c.mode(), c.capturedBy(), c.providerServiceMapId(),
				c.facilityId(), c.servicePointId(), SERVICE_LINE, c.deviceId(), c.capturedAt(), c.decisions(),
				c.evidenceIds(), c.proof(), c.guardian(), c.projectId(), c.configVersion(), c.declaration(),
				c.notifyRequest(), c.audioPlaybacks());
	}

	@Override
	@Transactional(readOnly = true)
	public List<MobilePatientConsents> getAll(MobileGetAllRequest request, AuthenticatedUser user) {
		if (request.ashaId() != null && !Objects.equals(request.ashaId().longValue(), user.userId())) {
			throw new ConsentApiException(ErrorCode.ACCESS_DENIED);
		}
		Instant from = request.fromDate().toInstant();
		Instant to = request.toDate().toInstant();
		List<Consent> events = consentRepository.findChangesForPatientsOf(user.auditName(), from, to);
		if (events.isEmpty()) {
			return List.of();
		}
		Map<Long, List<Consent>> byPatient = events.stream().collect(Collectors.groupingBy(
				Consent::getBeneficiaryRegId, LinkedHashMap::new, Collectors.toList()));
		List<ConsentPurpose> outcomes = purposeRepository
				.findByConsentIdInOrderByConsentPurposeIdAsc(events.stream().map(Consent::getConsentId).toList());
		Map<Long, List<ConsentPurpose>> current = purposeRepository
				.findByBeneficiaryRegIdInAndCurrentTrue(byPatient.keySet()).stream()
				.collect(Collectors.groupingBy(ConsentPurpose::getBeneficiaryRegId));
		Map<String, Purpose> byCode = ConsentViewMapper.latestByCode(purposes.findByPurposeCodeInAndActiveTrueAndDeletedFalse(
				current.values().stream().flatMap(List::stream).map(ConsentPurpose::getPurposeCode).distinct()
						.toList()));
		Map<Long, List<PendingAction>> pending = pendingActionService.pendingFor(byPatient.keySet(),
				NoticeContext.REGISTRATION, request.projectId(), SERVICE_LINE);
		return byPatient.entrySet().stream().map(e -> new MobilePatientConsents(e.getKey(),
				mapper.current(current.getOrDefault(e.getKey(), List.of()), byCode),
				mapper.history(e.getValue(), outcomes), pending.get(e.getKey()))).toList();
	}
}
