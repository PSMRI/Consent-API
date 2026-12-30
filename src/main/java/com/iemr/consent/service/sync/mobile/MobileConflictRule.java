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

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.iemr.consent.data.consent.Consent;
import com.iemr.consent.data.consent.ConsentPurpose;
import com.iemr.consent.data.consent.EventType;
import com.iemr.consent.repository.consent.ConsentPurposeRepository;
import com.iemr.consent.repository.consent.ConsentRepository;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;

/**
 * The offline conflict rule (proposal M8) for FLW mobile sync rows (feature 012). A row recorded offline arrives
 * late, so it is compared by capture time with each purpose's current decision: a later decision stays current and
 * the row is refused. On equal times a withdrawal (or turning a purpose off) wins over a consent, and a consent does
 * not win over a withdrawal. Applied only to mobile rows; the online APIs are unchanged.
 */
@Component
public class MobileConflictRule {

	static final String NEWER_DECISION = "A newer decision is already recorded for this purpose";

	private final ConsentPurposeRepository purposeRepository;

	private final ConsentRepository consentRepository;

	public MobileConflictRule(ConsentPurposeRepository purposeRepository, ConsentRepository consentRepository) {
		this.purposeRepository = purposeRepository;
		this.consentRepository = consentRepository;
	}

	/**
	 * @param benRegId   the patient
	 * @param codes      the purposes the row changes; {@code null} for every current purpose ({@code ALL})
	 * @param capturedAt the row's device time
	 * @param winsTie    {@code true} for a withdrawal or turning a purpose off
	 * @return the current version of each of those purposes that has a current decision, by code
	 * @throws ConsentApiException {@code STALE_VERSION} when a purpose's current decision is newer than the row
	 */
	public Map<String, Integer> check(Long benRegId, Collection<String> codes, Instant capturedAt, boolean winsTie) {
		List<ConsentPurpose> rows = purposeRepository.findByBeneficiaryRegIdAndCurrentTrue(benRegId).stream()
				.filter(row -> codes == null || codes.contains(row.getPurposeCode())).toList();
		Map<String, Integer> versions = new TreeMap<>();
		if (rows.isEmpty()) {
			return versions;
		}
		Map<String, Consent> events = consentRepository
				.findByConsentIdIn(rows.stream().map(ConsentPurpose::getConsentId).distinct().toList()).stream()
				.collect(Collectors.toMap(Consent::getConsentId, Function.identity()));
		for (ConsentPurpose row : rows) {
			if (isNewer(events.get(row.getConsentId()), capturedAt, winsTie)) {
				throw new ConsentApiException(ErrorCode.STALE_VERSION, NEWER_DECISION, row.getPurposeCode(), null);
			}
			versions.put(row.getPurposeCode(), row.getVersionNo());
		}
		return versions;
	}

	private static boolean isNewer(Consent source, Instant capturedAt, boolean winsTie) {
		int order = source.getCapturedAt().compareTo(capturedAt);
		return order > 0 || order == 0 && !winsTie && source.getEventType() == EventType.WITHDRAWAL;
	}
}
