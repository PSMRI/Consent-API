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

import java.util.List;

import com.iemr.consent.model.consent.ConsentPatterns;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Consent check request: may this patient's data be used for these purposes now?
 *
 * @param beneficiaryRegId the patient
 * @param purposeCodes     1 to 20 purpose codes, e.g. {@code P-REM} before an SMS reminder
 */
public record ConsentCheckRequest(@NotNull @Positive Long beneficiaryRegId,
		@NotEmpty @Size(max = 20)
		List<@NotNull @Size(max = 20) @Pattern(regexp = ConsentPatterns.CODE) String> purposeCodes) {
}
