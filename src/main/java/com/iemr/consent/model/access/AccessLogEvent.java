/*
<<<<<<< Updated upstream
 * AMRIT – Accessible Medical Records via Integrated Technology
=======
 * AMRIT – Accessible Medical Records via Integrated Technologies
>>>>>>> Stashed changes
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

package com.iemr.consent.model.access;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.iemr.consent.data.access.AccessAction;
import com.iemr.consent.data.access.AccessDecision;
import com.iemr.consent.model.consent.ConsentPatterns;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
<<<<<<< Updated upstream
 * One access to a patient record, as the app sends it (feature 022, APIs 27 and 28). The user is the logged-in user,
=======
 * One access to a patient record, as the app sends it. The user is the logged-in user,
>>>>>>> Stashed changes
 * never a field.
 *
 * @param clientEventId    made by the app (a UUID is best); a resend with the same ID is stored once
 * @param beneficiaryRegId the patient
 * @param screen           screen or service code, e.g. {@code ANC_VISIT}
 * @param action           VIEW, EDIT or PRINT
 * @param purposeCode      the purpose the access was for, when known
 * @param decision         ALLOWED or DENIED
 * @param denialReason     why it was denied, e.g. {@code CONSENT_WITHDRAWN}; only and always when DENIED
 * @param occurredAt       device or app time of the access
 */
public record AccessLogEvent(
		@NotNull @Pattern(regexp = CLIENT_EVENT_ID, message = "must be 8 to 64 letters, digits or dashes")
		String clientEventId,
		@NotNull @Positive Long beneficiaryRegId,
		@NotNull @Size(max = 50) @Pattern(regexp = ConsentPatterns.CODE) String screen,
		@NotNull AccessAction action,
		@Pattern(regexp = ConsentPatterns.PURPOSE_CODE) String purposeCode,
		@NotNull AccessDecision decision,
		@Size(max = 50) @Pattern(regexp = ConsentPatterns.CODE) String denialReason,
		@NotNull Instant occurredAt) {

	/** Letters, digits and dashes, 8 to 64 (a UUID fits). */
	public static final String CLIENT_EVENT_ID = "^[A-Za-z0-9-]{8,64}$";

	@JsonIgnore
	@AssertTrue(message = "is required when the decision is DENIED, and only then")
	public boolean isDenialReasonMatchingDecision() {
		return decision == null || (decision == AccessDecision.DENIED) == (denialReason != null);
	}
}
