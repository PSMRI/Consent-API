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

package com.iemr.consent.service.check;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.iemr.consent.data.consent.ConsentPurpose;
import com.iemr.consent.data.consent.PurposeStatus;
import com.iemr.consent.model.check.ConsentCheckRequest;
import com.iemr.consent.model.check.ConsentCheckResult;
import com.iemr.consent.repository.consent.ConsentPurposeRepository;
import com.iemr.consent.service.principal.EffectiveStatus;
import com.iemr.consent.utils.exception.ErrorCode;

/**
 * The consent check (API 25, proposal section 4): whether a patient's data may be used for each purpose now, from the
 * patient's current decision (cached in Redis, expiry worked out now). Service lines call it before SMS reminders,
 * sharing and teleconsultation, and refuse with 403 and the reason when it is not allowed.
 */
@Service
public class ConsentCheckService {

	private final ConsentPurposeRepository purposes;

	private final ConsentCheckCache cache;

	private final EffectiveStatus effectiveStatus;

	public ConsentCheckService(ConsentPurposeRepository purposes, ConsentCheckCache cache,
			EffectiveStatus effectiveStatus) {
		this.purposes = purposes;
		this.cache = cache;
		this.effectiveStatus = effectiveStatus;
	}

	public ConsentCheckResult check(ConsentCheckRequest request) {
		Long benRegId = request.beneficiaryRegId();
		List<CachedDecision> decisions = cache.get(benRegId).orElseGet(() -> {
			List<CachedDecision> loaded = purposes.findByBeneficiaryRegIdAndCurrentTrue(benRegId).stream()
					.map(row -> new CachedDecision(row.getPurposeCode(), row.getStatus(), row.getValidUntil(),
							row.getVersionNo()))
					.toList();
			cache.put(benRegId, loaded);
			return loaded;
		});
		Map<String, CachedDecision> byCode = decisions.stream()
				.collect(Collectors.toMap(CachedDecision::purposeCode, Function.identity(), (a, b) -> a));
		return new ConsentCheckResult(benRegId,
				request.purposeCodes().stream().map(code -> result(code, byCode.get(code))).toList());
	}

	private ConsentCheckResult.PurposeCheck result(String code, CachedDecision decision) {
		if (decision == null) {
			return new ConsentCheckResult.PurposeCheck(code, false, ErrorCode.CONSENT_NOT_FOUND.name(), null, null,
					null);
		}
		ConsentPurpose row = new ConsentPurpose();
		row.setStatus(decision.status());
		row.setValidUntil(decision.validUntil());
		PurposeStatus status = effectiveStatus.of(row);
		return new ConsentCheckResult.PurposeCheck(code, status == PurposeStatus.GRANTED, reason(status), status,
				decision.validUntil(), decision.versionNo());
	}

	static String reason(PurposeStatus status) {
		return switch (status) {
			case GRANTED -> null;
			case DENIED -> ErrorCode.CONSENT_DENIED.name();
			case WITHDRAWN -> ErrorCode.CONSENT_WITHDRAWN.name();
			case EXPIRED -> ErrorCode.CONSENT_EXPIRED.name();
			case RECONSENT_REQUIRED -> ErrorCode.RECONSENT_REQUIRED.name();
			case SUPERSEDED -> ErrorCode.CONSENT_NOT_FOUND.name();
		};
	}
}
