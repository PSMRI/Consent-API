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

import java.util.List;

import com.iemr.consent.model.consent.ConsentPatterns;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * API 24 body: staff raise an erasure request for a beneficiary at the desk or on a call (C21).
 *
 * @param beneficiaryRegId     the patient
 * @param purposeCodes         the data of these purposes; empty or {@code null} = all of the beneficiary's data
 * @param remarks              what the beneficiary asked, stored encrypted
 * @param serviceLine          where it was raised (MMU, TM, HWC, FLW …)
 * @param providerServiceMapId context
 * @param facilityId           context
 */
public record ErasureRequest(@NotNull @Positive Long beneficiaryRegId,
		@Size(max = 20) List<@NotNull @Size(max = 20) @Pattern(regexp = ConsentPatterns.CODE) String> purposeCodes,
		@Size(max = 500) String remarks,
		@Size(max = 30) @Pattern(regexp = ConsentPatterns.CODE) String serviceLine,
		@Positive Integer providerServiceMapId, @Positive Integer facilityId) {

	@Override
	public String toString() {
		return "ErasureRequest[beneficiaryRegId=" + beneficiaryRegId + ", purposeCodes=" + purposeCodes
				+ ", serviceLine=" + serviceLine + "]";
	}
}
