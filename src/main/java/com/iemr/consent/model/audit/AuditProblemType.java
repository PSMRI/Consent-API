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

<<<<<<< Updated upstream
/** What the integrity check found wrong with one audit entry (feature 023). */
=======
/** What the integrity check found wrong with one audit entry. */
>>>>>>> Stashed changes
public enum AuditProblemType {
	/** The entry's content no longer gives its stored hash: something in it was changed. */
	CONTENT_CHANGED,
	/** No entry in its chain has the hash this entry points back to: an earlier entry was removed or changed. */
	PREDECESSOR_MISSING
}
