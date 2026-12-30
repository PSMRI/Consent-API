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

package com.iemr.consent.model.audit;

import java.time.Instant;
import java.util.List;

/**
<<<<<<< Updated upstream
 * The result of the audit-log integrity check (feature 023).
=======
 * The result of the audit-log integrity check.
>>>>>>> Stashed changes
 *
 * @param intact            true when every entry checked is unchanged and linked to its predecessor
 * @param entriesChecked    how many entries were checked
 * @param chainsChecked     how many chains were walked (central and each van); 0 when only some entries were checked
 * @param checkedAt         when the check ran
 * @param problems          the entries that failed, oldest first, at most {@value #MAX_PROBLEMS}
 * @param problemsTruncated true when more entries failed than are listed
 */
public record AuditIntegrityReport(boolean intact, long entriesChecked, int chainsChecked, Instant checkedAt,
		List<AuditProblem> problems, boolean problemsTruncated) {

	/** The most problems listed in one report. */
	public static final int MAX_PROBLEMS = 100;
}
