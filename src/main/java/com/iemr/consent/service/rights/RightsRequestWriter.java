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
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.TreeSet;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.iemr.consent.config.RightsProperties;
import com.iemr.consent.data.AuditColumns;
import com.iemr.consent.data.consent.Consent;
import com.iemr.consent.data.rights.RightsChannel;
import com.iemr.consent.data.rights.RightsRequest;
import com.iemr.consent.data.rights.RightsRequestType;
import com.iemr.consent.data.rights.RightsStatus;
import com.iemr.consent.repository.rights.RightsRequestRepository;
import com.iemr.consent.service.audit.AuditLogService;
import com.iemr.consent.service.sync.SyncOrigin;
import com.iemr.consent.utils.crypto.FieldEncryptor;

/**
 * Opens rights requests (feature 021): the review of every withdrawal (C13), whatever the channel, and erasure requests
 * (C21). Each is audited as {@code RIGHTS_REQUEST_RAISED} with only the reference, type and channel.
 */
@Component
public class RightsRequestWriter {

	/** Source key of the review of a withdrawal event. */
	static final String WITHDRAWAL_KEY = "W:";

	private final RightsRequestRepository repository;

	private final AuditLogService audit;

	private final FieldEncryptor encryptor;

	private final RightsProperties settings;

	private final Clock clock;

	public RightsRequestWriter(RightsRequestRepository repository, AuditLogService audit, FieldEncryptor encryptor,
			RightsProperties settings, Clock clock) {
		this.repository = repository;
		this.audit = audit;
		this.encryptor = encryptor;
		this.settings = settings;
		this.clock = clock;
	}

	/**
	 * Opens the review of a withdrawal once, in the withdrawal's transaction. Central only: on a van the withdrawal is
	 * uploaded and central opens its review ({@link WithdrawalReviewSweep}).
	 */
	@Transactional(propagation = Propagation.MANDATORY)
	public void openWithdrawalReview(Consent withdrawal, Collection<String> purposeCodes, String sourceIp) {
		if (SyncOrigin.current().isVan()) {
			return;
		}
		String key = WITHDRAWAL_KEY + withdrawal.getConsentId();
		if (repository.findBySourceKey(key).isPresent()) {
			return;
		}
		RightsRequest request = newRequest(RightsRequestType.WITHDRAWAL_REVIEW, RightsChannel.SYSTEM, key,
				withdrawal.getBeneficiaryRegId(), null, AuditColumns.SYSTEM_USER);
		request.setConsentId(withdrawal.getConsentId());
		request.setPurposeCodes(join(purposeCodes));
		request.setServiceLine(withdrawal.getServiceLine());
		request.setProviderServiceMapId(withdrawal.getProviderServiceMapId());
		request.setFacilityId(withdrawal.getFacilityId());
		save(request, null, sourceIp);
	}

	/** Opens an erasure request; the caller has checked the source key was not used yet. */
	@Transactional
	public RightsRequest raiseErasure(ErasureInput input, String sourceIp) {
		RightsRequest request = newRequest(RightsRequestType.ERASURE, input.channel(), input.sourceKey(),
				input.beneficiaryRegId(), input.requestedBy(), input.createdBy());
		request.setConsentId(input.consentId());
		request.setPurposeCodes(join(input.purposeCodes()));
		request.setServiceLine(input.serviceLine());
		request.setProviderServiceMapId(input.providerServiceMapId());
		request.setFacilityId(input.facilityId());
		String remarks = input.remarks() == null ? "" : input.remarks().strip();
		request.setRemarksEncrypted(remarks.isEmpty() ? null : encryptor.encrypt(remarks));
		return save(request, input.requestedBy(), sourceIp);
	}

	private RightsRequest newRequest(RightsRequestType type, RightsChannel channel, String sourceKey, Long benRegId,
			Long requestedBy, String createdBy) {
		Instant now = clock.instant();
		RightsRequest request = new RightsRequest();
		request.setReferenceNo(ReferenceNumbers.next(clock, repository::existsByReferenceNo));
		request.setRequestType(type);
		request.setChannel(channel);
		request.setSourceKey(sourceKey);
		request.setBeneficiaryRegId(benRegId);
		request.setRequestedBy(requestedBy);
		request.setStatus(RightsStatus.OPEN);
		request.setRaisedAt(now);
		request.setDueAt(now.plus(Duration.ofDays(settings.dueDays())));
		request.setCreatedBy(createdBy);
		return request;
	}

	private RightsRequest save(RightsRequest request, Long initiator, String sourceIp) {
		RightsRequest saved = repository.saveAndFlush(request);
		audit.append(AuditLogService.RIGHTS_REQUEST_RAISED, saved.getConsentId(), saved.getBeneficiaryRegId(),
				"ref:" + saved.getReferenceNo() + ";type:" + saved.getRequestType() + ";channel:" + saved.getChannel(),
				saved.getStatus().name(), initiator, sourceIp);
		return saved;
	}

	/** Comma-separated sorted codes; {@code null} when none (= all of the beneficiary's data). */
	static String join(Collection<String> codes) {
		return codes == null || codes.isEmpty() ? null : String.join(",", new TreeSet<>(codes));
	}
}
