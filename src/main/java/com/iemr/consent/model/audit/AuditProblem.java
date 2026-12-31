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

/**
<<<<<<< Updated upstream
 * One audit entry that failed the integrity check (feature 023).
=======
 * One audit entry that failed the integrity check.
>>>>>>> Stashed changes
 *
 * @param entryId the entry's ID in {@code cm_audit_log}
 * @param chain   {@code CENTRAL}, {@code VAN:<vanId>} (entries uploaded by a van) or {@code LOCAL} (on a van)
 * @param problem what is wrong
 */
public record AuditProblem(Long entryId, String chain, AuditProblemType problem) {
}
