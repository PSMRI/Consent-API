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

/**
 * One rights request in full for the reviewer (A12): the beneficiary's name and the decrypted remarks and notes. Every
 * read is audited.
 *
 * @param requestedBy staff user ID; 0 = the beneficiary on the portal; {@code null} = opened for a withdrawal
 */
public record RightsRequestDetail(String referenceNo, RightsRequestType requestType, RightsChannel channel,
		Long beneficiaryRegId, String beneficiaryName, String consentId, List<String> purposeCodes,
		String serviceLine, Integer providerServiceMapId, Integer facilityId, Long requestedBy, String remarks,
		RightsStatus status, Instant raisedAt, Instant dueAt, boolean overdue, RightsDecision decision,
		String legalReason, String decisionNote, Long decidedBy, Instant decidedAt, String completionNote,
		Long completedBy, Instant completedAt) {

	@Override
	public String toString() {
		return "RightsRequestDetail[referenceNo=" + referenceNo + ", status=" + status + "]";
	}
}
