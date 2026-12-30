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

package com.iemr.consent.model.check;

import java.time.Instant;
import java.util.List;

import com.iemr.consent.data.consent.PurposeStatus;

/**
 * Consent check answer: one entry per purpose asked, in the order asked. A service refuses with HTTP 403 and
 * {@code error.code} = {@code reason} when {@code allowed} is false.
 */
public record ConsentCheckResult(Long beneficiaryRegId, List<PurposeCheck> results) {

	/**
	 * @param allowed    the purpose is granted and not expired
	 * @param reason     {@code null} when allowed; else CONSENT_NOT_FOUND, CONSENT_DENIED, CONSENT_WITHDRAWN,
	 *                   CONSENT_EXPIRED or RECONSENT_REQUIRED
	 * @param status     the patient's decision today; {@code null} when none is recorded
	 * @param validUntil when the grant ends; {@code null} = no end
	 */
	public record PurposeCheck(String purposeCode, boolean allowed, String reason, PurposeStatus status,
			Instant validUntil, Integer versionNo) {
	}
}
