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

package com.iemr.consent.service.audit;

/** Appends to the tamper-evident consent audit log, inside the caller's transaction. */
public interface AuditLogService {

	/** Audit action for a saved consent. */
	String CONSENT_CAPTURED = "CONSENT_CAPTURED";

	/** Audit action for a preference change. */
	String PREFERENCE_CHANGED = "PREFERENCE_CHANGED";

	/** Audit action for a withdrawal. */
	String CONSENT_WITHDRAWN = "CONSENT_WITHDRAWN";

	/**
	 * Audit actions for access grants. Their {@code consentId} is null and their purpose summary is
	 * {@code grant:<grantId>}; the grant row holds the purposes.
	 */
	String ACCESS_REQUESTED = "ACCESS_REQUESTED";

	/** See {@link #ACCESS_REQUESTED}. */
	String ACCESS_APPROVED = "ACCESS_APPROVED";

	/** See {@link #ACCESS_REQUESTED}. */
	String ACCESS_REVOKED = "ACCESS_REVOKED";

	/**
	 * Audit action for unlinked evidence removed by the clean-up job. Its {@code consentId} is
	 * null and its purpose summary is {@code evidence:<evidenceId>}; no personal data.
	 */
	String EVIDENCE_PURGED = "EVIDENCE_PURGED";

	/**
	 * Audit action for a proof file played or downloaded. Summary {@code evidence:<id>;type:<type>}, status
	 * VIEWED or DOWNLOADED; no personal data.
	 */
	String EVIDENCE_ACCESSED = "EVIDENCE_ACCESSED";

	/**
	 * Audit action for a consent read in full. Summary {@code P-REG:GRANTED,…}, status VIEWED; no
	 * personal data.
	 */
	String CONSENT_VIEWED = "CONSENT_VIEWED";

	/** The beneficiary read their consent on the portal after an OTP; no staff initiator. */
	String BENEFICIARY_VIEWED = "BENEFICIARY_VIEWED";

	/**
	 * Audit action for a published notice. Its {@code consentId} is null and its purpose summary is
	 * {@code notice:<id>;project:<id>;context:<ctx>;v:<n>;langs:<codes>;material:<bool>}; no notice text.
	 */
	String NOTICE_PUBLISHED = "NOTICE_PUBLISHED";

	/**
	 * Audit action for a saved notice draft. Summary
	 * {@code notice:<id>;project:<id>;context:<ctx>;v:<n>}; no notice text.
	 */
	String NOTICE_DRAFT_SAVED = "NOTICE_DRAFT_SAVED";

	/**
	 * Audit action for a checked legacy file. Its {@code consentId} and patient are null and its
	 * summary is {@code batch:<id>;rows:<n>;valid:<v>}; no names, remarks or Beneficiary IDs.
	 */
	String LEGACY_CHECKED = "LEGACY_CHECKED";

	/**
	 * Audit action for an imported legacy consent. Summary
	 * {@code P-REG:GRANTED,…;batch:<id>;row:<n>}; no names, remarks or Beneficiary IDs.
	 */
	String LEGACY_IMPORTED = "LEGACY_IMPORTED";

	/**
	 * Audit action for a new rights request: the review of a withdrawal or an erasure request. Summary
	 * {@code ref:<referenceNo>;type:<type>;channel:<channel>}; no remarks.
	 */
	String RIGHTS_REQUEST_RAISED = "RIGHTS_REQUEST_RAISED";

	/** Audit action for a reviewer reading a rights request in full. Summary {@code ref:<referenceNo>}. */
	String RIGHTS_REQUEST_VIEWED = "RIGHTS_REQUEST_VIEWED";

	/** Audit action for a review decision. Summary {@code ref:<referenceNo>;decision:<decision>}; no notes. */
	String RIGHTS_REQUEST_DECIDED = "RIGHTS_REQUEST_DECIDED";

	/** Audit action for a completed anonymisation or deletion. Summary {@code ref:<referenceNo>}; no notes. */
	String RIGHTS_REQUEST_COMPLETED = "RIGHTS_REQUEST_COMPLETED";

	/**
<<<<<<< Updated upstream
	 * Audit action for a DPO export of one patient's records (feature 023). Summary
=======
<<<<<<< Updated upstream
=======
	 * Audit action for a DPO export of one patient's records. Summary
>>>>>>> Stashed changes
	 * {@code reason:<reason>;consents:<n>;proofs:<n>;entries:<n>;intact:<bool>}, status EXPORTED; no personal data.
	 */
	String DPO_EXPORTED = "DPO_EXPORTED";

	/**
<<<<<<< Updated upstream
=======
>>>>>>> Stashed changes
>>>>>>> Stashed changes
	 * @param purposeSummary purpose codes with statuses, e.g. {@code P-REG:GRANTED,P-REM:DENIED}; no
	 *                       personal values
	 */
	void append(String action, String consentId, Long beneficiaryRegId, String purposeSummary, String status,
			Long initiator, String sourceIp);
}
