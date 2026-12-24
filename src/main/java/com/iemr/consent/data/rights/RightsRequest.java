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

package com.iemr.consent.data.rights;

import java.time.Instant;

import com.iemr.consent.data.AuditColumns;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A withdrawal review or an erasure request ({@code cm_rights_request}, AMRIT-DB V46 section 6, feature 021). Central
 * only. Remarks and notes are stored encrypted; the decision is recorded here, the deletion itself is done by the team
 * that owns the data and then marked complete.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "cm_rights_request")
public class RightsRequest extends AuditColumns {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "RightsRequestID")
	private Long rightsRequestId;

	/** Given to the beneficiary: {@code RR} + India date {@code yyMMdd} + 5 digits. */
	@Column(name = "ReferenceNo")
	private String referenceNo;

	@Enumerated(EnumType.STRING)
	@Column(name = "RequestType")
	private RightsRequestType requestType;

	/** One row per withdrawal ({@code W:<consentId>}) or per {@code Idempotency-Key}. */
	@Column(name = "SourceKey")
	private String sourceKey;

	@Column(name = "BeneficiaryRegID")
	private Long beneficiaryRegId;

	@Column(name = "ConsentID")
	private String consentId;

	/** Comma-separated purpose codes; {@code null} = all of the beneficiary's data. */
	@Column(name = "PurposeCodes")
	private String purposeCodes;

	@Enumerated(EnumType.STRING)
	@Column(name = "Channel")
	private RightsChannel channel;

	@Column(name = "ServiceLine")
	private String serviceLine;

	@Column(name = "ProviderServiceMapID")
	private Integer providerServiceMapId;

	@Column(name = "FacilityID")
	private Integer facilityId;

	/** Staff user; 0 = the beneficiary on the portal; {@code null} = opened by the system. */
	@Column(name = "RequestedBy")
	private Long requestedBy;

	@Column(name = "RemarksEncrypted")
	private String remarksEncrypted;

	@Enumerated(EnumType.STRING)
	@Column(name = "Status")
	private RightsStatus status;

	@Column(name = "RaisedAt")
	private Instant raisedAt;

	@Column(name = "DueAt")
	private Instant dueAt;

	@Enumerated(EnumType.STRING)
	@Column(name = "Decision")
	private RightsDecision decision;

	@Column(name = "LegalReason")
	private String legalReason;

	@Column(name = "DecisionNoteEncrypted")
	private String decisionNoteEncrypted;

	@Column(name = "DecidedBy")
	private Long decidedBy;

	@Column(name = "DecidedAt")
	private Instant decidedAt;

	@Column(name = "CompletionNoteEncrypted")
	private String completionNoteEncrypted;

	@Column(name = "CompletedBy")
	private Long completedBy;

	@Column(name = "CompletedAt")
	private Instant completedAt;

	@Override
	public String toString() {
		return "RightsRequest[referenceNo=" + referenceNo + ", type=" + requestType + ", status=" + status + "]";
	}
}
