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

package com.iemr.consent.model.legacy;

import java.util.List;

import com.iemr.consent.data.legacy.LegacyRowStatus;

/**
 * One row of a legacy batch as returned by the check and the import: no names, remarks or internal IDs.
 *
 * @param beneficiaryId the 12-digit Beneficiary ID as it was in the file
 * @param reasons       why the row is {@code ERROR} or {@code SKIPPED}; empty otherwise
 */
public record LegacyRowView(Integer rowNo, String beneficiaryId, LegacyRowStatus status, List<String> reasons) {
}
