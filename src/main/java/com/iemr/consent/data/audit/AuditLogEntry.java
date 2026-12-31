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

package com.iemr.consent.data.audit;

import java.time.Instant;

import com.iemr.consent.data.AuditColumns;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One hash-chained, append-only audit entry ({@code cm_audit_log}): {@code EntryHash} =
 * SHA-256 of {@code PrevHash} and the entry's content. Holds IDs and codes only, no personal
 * values. Carries the standard columns of {@link AuditColumns}, which are not part of the hash (feature 009).
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "cm_audit_log")
public class AuditLogEntry extends AuditColumns {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ID")
	private Long id;

	@Column(name = "Action")
	private String action;

	@Column(name = "ConsentID")
	private String consentId;

	@Column(name = "BeneficiaryRegID")
	private Long beneficiaryRegId;

	@Column(name = "Purpose")
	private String purpose;

	@Column(name = "Status")
	private String status;

	@Column(name = "Initiator")
	private Long initiator;

	@Column(name = "SourceIP")
	private String sourceIp;

	@Column(name = "CreatedAt")
	private Instant createdAt;

	@Column(name = "PrevHash")
	private String prevHash;

	@Column(name = "EntryHash")
	private String entryHash;
}
