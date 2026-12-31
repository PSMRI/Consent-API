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

package com.iemr.consent.service.sync;

import com.iemr.consent.model.sync.EvidencePushResult;
import com.iemr.consent.model.sync.EvidenceReceiveResult;

/**
 * Moves evidence files between a van and central (feature 011). Evidence rows travel with the existing table sync;
 * the encrypted files are not in the database, so they follow through these two calls.
 */
public interface EvidenceSyncService {

	/**
	 * Central: stores the file of an evidence row that arrived through the table sync.
	 *
	 * @param evidenceId the evidence ID (a UUID)
	 * @param sha256     the SHA-256 the sender computed
	 * @param content    the file
	 * @return whether it was stored now or was already there
	 */
	EvidenceReceiveResult receive(String evidenceId, String sha256, byte[] content);

	/**
	 * Van: pushes to central every linked file whose row has reached central and whose file has not.
	 *
	 * @param serverAuthorization central session key (MMU-API's {@code ServerAuthorization})
	 * @return counts of this run
	 */
	EvidencePushResult push(String serverAuthorization);
}
