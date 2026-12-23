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

import java.time.Instant;
import java.util.List;

import com.iemr.consent.data.rights.RightsChannel;
import com.iemr.consent.data.rights.RightsDecision;
import com.iemr.consent.data.rights.RightsRequestType;
import com.iemr.consent.data.rights.RightsStatus;

/** One row of the review queue (A11): no names, remarks or notes. {@code overdue} = still open after {@code dueAt}. */
public record RightsRequestSummary(String referenceNo, RightsRequestType requestType, RightsChannel channel,
		Long beneficiaryRegId, String consentId, List<String> purposeCodes, String serviceLine, RightsStatus status,
		RightsDecision decision, Instant raisedAt, Instant dueAt, boolean overdue) {
}
