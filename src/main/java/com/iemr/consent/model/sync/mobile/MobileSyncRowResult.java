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

package com.iemr.consent.model.sync.mobile;

import java.util.List;
import java.util.UUID;

import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.response.FieldErrorDetail;

/**
 * The answer for one FLW mobile sync row (feature 012, API 20).
 *
 * @param localId     the row's device id, as sent
 * @param status      saved, already saved, or refused
 * @param consentId   the server consent id of the event, when saved or already saved
 * @param errorCode   the refusal's error code (the same codes as APIs 7, 10 and 11), when refused
 * @param message     a safe message, when refused
 * @param purposeCode the purpose the refusal is about, if any
 * @param details     field errors, when refused for invalid fields
 */
public record MobileSyncRowResult(UUID localId, MobileRowStatus status, String consentId, String errorCode,
		String message, String purposeCode, List<FieldErrorDetail> details) {

	public static MobileSyncRowResult saved(UUID localId, String consentId) {
		return new MobileSyncRowResult(localId, MobileRowStatus.SAVED, consentId, null, null, null, null);
	}

	public static MobileSyncRowResult duplicate(UUID localId, String consentId) {
		return new MobileSyncRowResult(localId, MobileRowStatus.DUPLICATE, consentId, null, null, null, null);
	}

	public static MobileSyncRowResult rejected(UUID localId, ConsentApiException e) {
		return new MobileSyncRowResult(localId, MobileRowStatus.REJECTED, null, e.getErrorCode().name(),
				e.getMessage(), e.getPurposeCode(), e.getDetails());
	}
}
