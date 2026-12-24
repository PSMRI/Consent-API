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

package com.iemr.consent.service.rights;

import java.util.List;

import com.iemr.consent.data.rights.RightsChannel;

/**
 * An erasure request to open, from staff (API 24) or the portal (P5).
 *
 * @param sourceKey   {@code E:<requestedBy>:<Idempotency-Key>}: one request per key
 * @param requestedBy staff user ID, or 0 for the beneficiary on the portal
 * @param createdBy   value of the {@code CreatedBy} column
 */
public record ErasureInput(RightsChannel channel, String sourceKey, Long beneficiaryRegId, String consentId,
		List<String> purposeCodes, String remarks, String serviceLine, Integer providerServiceMapId, Integer facilityId,
		Long requestedBy, String createdBy) {

	@Override
	public String toString() {
		return "ErasureInput[channel=" + channel + ", beneficiaryRegId=" + beneficiaryRegId + "]";
	}
}
