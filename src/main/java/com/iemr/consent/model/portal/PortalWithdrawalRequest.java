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

package com.iemr.consent.model.portal;

import com.iemr.consent.model.principal.PurposeSelection;
import com.iemr.consent.model.consent.ConsentPatterns;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Portal withdrawal request: the beneficiary withdraws {@code "ALL"} the granted purposes of the consent in the SMS, or the codes
 * listed. {@code remarks} are stored encrypted and never shown on the portal.
 *
 * @param purposeCodes {@code "ALL"} or a list of this consent's purpose codes
 * @param reason       optional reason code, as in a staff-recorded withdrawal
 * @param remarks      optional free text
 */
public record PortalWithdrawalRequest(@NotNull PurposeSelection purposeCodes,
		@Size(max = 50) @Pattern(regexp = ConsentPatterns.CODE) String reason,
		@Size(max = 500) String remarks) {

	@Override
	public String toString() {
		return "PortalWithdrawalRequest[purposeCodes=" + purposeCodes + ", reason=" + reason + "]";
	}
}
