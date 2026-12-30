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

import java.time.Instant;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.iemr.consent.model.consent.SaveConsentRequest;
import com.iemr.consent.model.principal.PreferenceRequest;
import com.iemr.consent.model.principal.WithdrawalRequest;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * One row of an FLW mobile upsync (feature 012, API 20): something an ASHA recorded on the device, with the
 * device-generated {@code localId} that makes a resend safe. The row carries exactly the body of its type: API 7's
 * for {@code CONSENT}, API 10's for {@code PREFERENCE}, API 11's for {@code WITHDRAWAL}.
 *
 * @param localId          device-generated id; the row's idempotency key
 * @param type             what the row records
 * @param beneficiaryRegId the patient; required for {@code PREFERENCE} and {@code WITHDRAWAL} (a consent carries
 *                         its own)
 * @param capturedAt       device time of the change; required for {@code PREFERENCE} and {@code WITHDRAWAL} (a
 *                         consent carries its own)
 * @param consent          the consent, for {@code CONSENT}
 * @param preference       the change, for {@code PREFERENCE}
 * @param withdrawal       the withdrawal, for {@code WITHDRAWAL}
 */
public record MobileSyncRow(@NotNull UUID localId, @NotNull MobileRowType type, @Positive Long beneficiaryRegId,
		Instant capturedAt, @Valid SaveConsentRequest consent, @Valid PreferenceRequest preference,
		@Valid WithdrawalRequest withdrawal) {

	@JsonIgnore
	@AssertTrue(message = "must carry exactly the body of its type")
	public boolean isBodyMatchingType() {
		if (type == null) {
			return true;
		}
		return switch (type) {
			case CONSENT -> consent != null && preference == null && withdrawal == null;
			case PREFERENCE -> preference != null && consent == null && withdrawal == null;
			case WITHDRAWAL -> withdrawal != null && consent == null && preference == null;
		};
	}

	@JsonIgnore
	@AssertTrue(message = "beneficiaryRegId and capturedAt are required for a preference change or withdrawal")
	public boolean isChangeTargetPresent() {
		return type == null || type == MobileRowType.CONSENT || beneficiaryRegId != null && capturedAt != null;
	}

	/** @return the device time of the row, or {@code null} when it is missing */
	public Instant captureTime() {
		return type == MobileRowType.CONSENT && consent != null ? consent.capturedAt() : capturedAt;
	}

	@Override
	public String toString() {
		return "MobileSyncRow[localId=" + localId + ", type=" + type + "]";
	}
}
