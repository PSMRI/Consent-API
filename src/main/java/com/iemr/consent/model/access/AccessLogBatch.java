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

import java.util.List;

import com.iemr.consent.model.consent.ConsentPatterns;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
<<<<<<< Updated upstream
 * A batch of data-access log entries (feature 022). Each entry is checked and stored on its own and gets its own
 * result.
 *
 * @param serviceLine where the accesses happened (MMU, TM, HWC, 104 …); required by API 27, ignored by API 28 (FLW)
=======
 * A batch of data-access log entries. Each entry is checked and stored on its own and gets its own
 * result.
 *
 * @param serviceLine where the accesses happened (MMU, TM, HWC, 104 …); required online, ignored by the mobile sync (always FLW)
>>>>>>> Stashed changes
 * @param events      1 to {@value #MAX_EVENTS} entries
 */
public record AccessLogBatch(@Size(max = 30) @Pattern(regexp = ConsentPatterns.CODE) String serviceLine,
		@NotNull @Size(min = 1, max = MAX_EVENTS) List<AccessLogEvent> events) {

	/** The most entries in one call. */
	public static final int MAX_EVENTS = 500;
}
