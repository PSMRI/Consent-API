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

package com.iemr.consent.data.access;

<<<<<<< Updated upstream
/** Whether access to a patient record was allowed (feature 022, {@code cm_data_access_log.Decision}). */
=======
/** Whether access to a patient record was allowed ({@code cm_data_access_log.Decision}). */
>>>>>>> Stashed changes
public enum AccessDecision {
	/** The user was allowed to view, edit or print the record. */
	ALLOWED,
	/** The app refused the access, for example because consent was withdrawn. */
	DENIED
}
