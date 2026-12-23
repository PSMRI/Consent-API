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

package com.iemr.consent.model.rights;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.iemr.consent.data.rights.RightsDecision;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * A13 body: the reviewer's decision. KEEP needs the legal reason the data must be kept (e.g. clinical record
 * retention).
 *
 * @param note optional, stored encrypted
 */
public record RightsDecisionRequest(@NotNull RightsDecision decision, @Size(max = 500) String legalReason,
		@Size(max = 1000) String note) {

	@JsonIgnore
	@AssertTrue(message = "is required to keep the data")
	public boolean isLegalReason() {
		return decision != RightsDecision.KEEP || (legalReason != null && !legalReason.isBlank());
	}

	@Override
	public String toString() {
		return "RightsDecisionRequest[decision=" + decision + "]";
	}
}
