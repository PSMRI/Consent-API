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

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.iemr.consent.data.evidence.AudioType;
import com.iemr.consent.data.evidence.EvidenceType;
import com.iemr.consent.model.principal.PatientConsents;

/**
<<<<<<< Updated upstream
 * One patient's records for an audit or a regulator request (feature 023): the consent history, the proof details,
 * the audit entries and their integrity check. Proof files and witness names are not included; open the consent
 * (API 17) for those.
=======
 * One patient's records for an audit or a regulator request: the consent history, the proof details,
 * the audit entries and their integrity check. Proof files and witness names are not included; open the consent
 * for those.
>>>>>>> Stashed changes
 *
 * @param beneficiaryRegId the patient
 * @param generatedAt      when the export was made
 * @param generatedBy      the DPO's user ID
<<<<<<< Updated upstream
 * @param consents         current decisions and the full history (as API 8)
=======
 * @param consents         current decisions and the full history (as in the patient's consents view)
>>>>>>> Stashed changes
 * @param proofs           every proof row of the patient's consent events, oldest first
 * @param auditEntries     every audit entry about the patient, oldest first
 * @param integrity        the integrity check of those entries
 */
public record DpoExport(Long beneficiaryRegId, Instant generatedAt, Long generatedBy, PatientConsents consents,
		List<Proof> proofs, List<AuditEntry> auditEntries, AuditIntegrityReport integrity) {

	/** One proof row, without the file or personal values. */
	public record Proof(String evidenceId, String consentId, EvidenceType type, String sha256, String contentType,
			Long sizeBytes, BigDecimal durationSec, String otpStatus, String maskedPhone, String witnessRelationship,
			AudioType audioType, Instant playbackStartedAt, Instant playbackEndedAt, Boolean playedToEnd,
			Instant createdAt) {
	}

	/** One audit entry as stored, with its hashes. */
	public record AuditEntry(Long id, String action, String consentId, String purpose, String status,
			Long initiator, String sourceIp, Instant createdAt, Integer vanId, String prevHash, String entryHash) {
	}
}
