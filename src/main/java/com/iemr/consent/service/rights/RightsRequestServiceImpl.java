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

package com.iemr.consent.service.rights;

import java.time.Clock;
import java.util.Arrays;
import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.iemr.consent.data.consent.Consent;
import com.iemr.consent.data.rights.RightsChannel;
import com.iemr.consent.data.rights.RightsDecision;
import com.iemr.consent.data.rights.RightsRequest;
import com.iemr.consent.data.rights.RightsRequestType;
import com.iemr.consent.data.rights.RightsStatus;
import com.iemr.consent.model.rights.ErasureRequest;
import com.iemr.consent.model.rights.RightsCompletionRequest;
import com.iemr.consent.model.rights.RightsDecisionRequest;
import com.iemr.consent.model.rights.RightsRequestDetail;
import com.iemr.consent.model.rights.RightsRequestPage;
import com.iemr.consent.model.rights.RightsRequestSummary;
import com.iemr.consent.model.rights.RightsRequestView;
import com.iemr.consent.repository.consent.BeneficiaryName;
import com.iemr.consent.repository.consent.ConsentRepository;
import com.iemr.consent.repository.rights.RightsRequestRepository;
import com.iemr.consent.service.audit.AuditLogService;
import com.iemr.consent.utils.auth.AuthenticatedUser;
import com.iemr.consent.utils.crypto.FieldEncryptor;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;

/**
 * Rights requests (feature 021). Erasure requests are idempotent by {@code Idempotency-Key} per requester; decisions
 * and completions are taken on the locked row and audited. Remarks and notes are encrypted and never logged.
 */
@Service
public class RightsRequestServiceImpl implements RightsRequestService {

	/** The beneficiary on the portal (no AMRIT user). */
	static final long PORTAL_USER = 0L;

	static final String PORTAL_NAME = "beneficiary-portal";

	private final RightsRequestRepository repository;

	private final RightsRequestWriter writer;

	private final ConsentRepository consents;

	private final FieldEncryptor encryptor;

	private final AuditLogService audit;

	private final Clock clock;

	public RightsRequestServiceImpl(RightsRequestRepository repository, RightsRequestWriter writer,
			ConsentRepository consents, FieldEncryptor encryptor, AuditLogService audit, Clock clock) {
		this.repository = repository;
		this.writer = writer;
		this.consents = consents;
		this.encryptor = encryptor;
		this.audit = audit;
		this.clock = clock;
	}

	@Override
	public RightsRequestView raiseErasure(ErasureRequest request, String requestKey, AuthenticatedUser user,
			String sourceIp) {
		ErasureInput input = new ErasureInput(RightsChannel.STAFF, sourceKey(user.userId(), requestKey),
				request.beneficiaryRegId(), null, request.purposeCodes(), request.remarks(), request.serviceLine(),
				request.providerServiceMapId(), request.facilityId(), user.userId(), user.auditName());
		return view(raiseOnce(input, sourceIp));
	}

	@Override
	public RightsRequestView raiseFromPortal(String consentId, String remarks, String requestKey, String sourceIp) {
		Consent consent = consents.findById(consentId)
				.orElseThrow(() -> new ConsentApiException(ErrorCode.NOT_FOUND));
		ErasureInput input = new ErasureInput(RightsChannel.PORTAL, sourceKey(PORTAL_USER, requestKey),
				consent.getBeneficiaryRegId(), consentId, null, remarks, consent.getServiceLine(),
				consent.getProviderServiceMapId(), consent.getFacilityId(), PORTAL_USER, PORTAL_NAME);
		return view(raiseOnce(input, sourceIp));
	}

	/** A repeat of the key for the same patient returns the stored request; for another patient it conflicts. */
	private RightsRequest raiseOnce(ErasureInput input, String sourceIp) {
		RightsRequest existing = repository.findBySourceKey(input.sourceKey()).orElse(null);
		if (existing == null) {
			try {
				return writer.raiseErasure(input, sourceIp);
			} catch (DataIntegrityViolationException e) {
				existing = repository.findBySourceKey(input.sourceKey())
						.orElseThrow(() -> new ConsentApiException(ErrorCode.STATE_CONFLICT));
			}
		}
		if (!existing.getBeneficiaryRegId().equals(input.beneficiaryRegId())) {
			throw new ConsentApiException(ErrorCode.STATE_CONFLICT);
		}
		return existing;
	}

	private static String sourceKey(long requestedBy, String requestKey) {
		return "E:" + requestedBy + ":" + requestKey;
	}

	@Override
	public List<RightsRequestView> forPatient(Long benRegId, boolean erasureOnly) {
		return repository.findByBeneficiaryRegIdOrderByRaisedAtDesc(benRegId).stream()
				.filter(r -> !erasureOnly || r.getRequestType() == RightsRequestType.ERASURE)
				.map(RightsRequestServiceImpl::view).toList();
	}

	@Override
	public RightsRequestPage search(RightsStatus status, RightsRequestType type, int page, int size) {
		Page<RightsRequest> found = repository.search(status, type, PageRequest.of(page, size));
		List<RightsRequestSummary> items = found.getContent().stream()
				.map(r -> new RightsRequestSummary(r.getReferenceNo(), r.getRequestType(), r.getChannel(),
						r.getBeneficiaryRegId(), r.getConsentId(), codes(r.getPurposeCodes()), r.getServiceLine(),
						r.getStatus(), r.getDecision(), r.getRaisedAt(), r.getDueAt(), overdue(r)))
				.toList();
		return new RightsRequestPage(items, page, size, found.getTotalElements());
	}

	@Override
	@Transactional
	public RightsRequestDetail detail(String referenceNo, AuthenticatedUser user, String sourceIp) {
		RightsRequest request = repository.findByReferenceNo(referenceNo)
				.orElseThrow(() -> new ConsentApiException(ErrorCode.NOT_FOUND));
		audit.append(AuditLogService.RIGHTS_REQUEST_VIEWED, request.getConsentId(), request.getBeneficiaryRegId(),
				"ref:" + referenceNo, request.getStatus().name(), user.userId(), sourceIp);
		return detail(request);
	}

	@Override
	@Transactional
	public RightsRequestDetail decide(String referenceNo, RightsDecisionRequest body, AuthenticatedUser user,
			String sourceIp) {
		RightsRequest request = locked(referenceNo);
		if (request.getStatus() != RightsStatus.OPEN) {
			if (request.getDecision() == body.decision()) {
				return detail(request);
			}
			throw new ConsentApiException(ErrorCode.STATE_CONFLICT, "This request is already decided", null, null);
		}
		request.setDecision(body.decision());
		request.setLegalReason(blankToNull(body.legalReason()));
		request.setDecisionNoteEncrypted(encrypt(body.note()));
		request.setDecidedBy(user.userId());
		request.setDecidedAt(clock.instant());
		request.setStatus(body.decision() == RightsDecision.KEEP ? RightsStatus.CLOSED : RightsStatus.ACTION_PENDING);
		request.setModifiedBy(user.auditName());
		RightsRequest saved = repository.saveAndFlush(request);
		audit.append(AuditLogService.RIGHTS_REQUEST_DECIDED, saved.getConsentId(), saved.getBeneficiaryRegId(),
				"ref:" + referenceNo + ";decision:" + body.decision(), saved.getStatus().name(), user.userId(),
				sourceIp);
		return detail(saved);
	}

	@Override
	@Transactional
	public RightsRequestDetail complete(String referenceNo, RightsCompletionRequest body, AuthenticatedUser user,
			String sourceIp) {
		RightsRequest request = locked(referenceNo);
		if (request.getCompletedAt() != null) {
			return detail(request);
		}
		if (request.getStatus() != RightsStatus.ACTION_PENDING) {
			throw new ConsentApiException(ErrorCode.STATE_CONFLICT,
					"Only an anonymise or delete decision can be completed", null, null);
		}
		request.setCompletionNoteEncrypted(encrypt(body.note()));
		request.setCompletedBy(user.userId());
		request.setCompletedAt(clock.instant());
		request.setStatus(RightsStatus.CLOSED);
		request.setModifiedBy(user.auditName());
		RightsRequest saved = repository.saveAndFlush(request);
		audit.append(AuditLogService.RIGHTS_REQUEST_COMPLETED, saved.getConsentId(), saved.getBeneficiaryRegId(),
				"ref:" + referenceNo, saved.getStatus().name(), user.userId(), sourceIp);
		return detail(saved);
	}

	private RightsRequest locked(String referenceNo) {
		return repository.findLockedByReferenceNo(referenceNo)
				.orElseThrow(() -> new ConsentApiException(ErrorCode.NOT_FOUND));
	}

	private RightsRequestDetail detail(RightsRequest r) {
		String name = consents.findBeneficiaryName(r.getBeneficiaryRegId()).map(BeneficiaryName::fullName)
				.orElse(null);
		return new RightsRequestDetail(r.getReferenceNo(), r.getRequestType(), r.getChannel(), r.getBeneficiaryRegId(),
				name, r.getConsentId(), codes(r.getPurposeCodes()), r.getServiceLine(), r.getProviderServiceMapId(),
				r.getFacilityId(), r.getRequestedBy(), decrypt(r.getRemarksEncrypted()), r.getStatus(),
				r.getRaisedAt(), r.getDueAt(), overdue(r), r.getDecision(), r.getLegalReason(),
				decrypt(r.getDecisionNoteEncrypted()), r.getDecidedBy(), r.getDecidedAt(),
				decrypt(r.getCompletionNoteEncrypted()), r.getCompletedBy(), r.getCompletedAt());
	}

	static RightsRequestView view(RightsRequest r) {
		return new RightsRequestView(r.getReferenceNo(), r.getRequestType(), r.getStatus(), r.getDecision(),
				codes(r.getPurposeCodes()), r.getRaisedAt(), r.getDueAt(), r.getDecidedAt(), r.getCompletedAt());
	}

	private boolean overdue(RightsRequest r) {
		return r.getStatus() == RightsStatus.OPEN && r.getDueAt().isBefore(clock.instant());
	}

	static List<String> codes(String purposeCodes) {
		return purposeCodes == null ? List.of() : Arrays.stream(purposeCodes.split(",")).toList();
	}

	private String encrypt(String text) {
		String value = blankToNull(text);
		return value == null ? null : encryptor.encrypt(value);
	}

	private String decrypt(String encrypted) {
		return encrypted == null ? null : encryptor.decrypt(encrypted);
	}

	private static String blankToNull(String text) {
		return text == null || text.isBlank() ? null : text.strip();
	}
}
