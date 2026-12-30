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

package com.iemr.consent.data.consent;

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
 * The guardian who consented for a patient ({@code cm_guardian_link}). Name and phone hold
 * {@code FieldEncryptor} output, never plain values.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "cm_guardian_link")
public class GuardianLink extends AuditColumns {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "GuardianLinkID")
	private Long guardianLinkId;

	@Column(name = "ConsentID")
	private String consentId;

	@Column(name = "BeneficiaryRegID")
	private Long beneficiaryRegId;

	@Enumerated(EnumType.STRING)
	@Column(name = "GuardianType")
	private GuardianType guardianType;

	@Column(name = "GuardianName")
	private String guardianNameEncrypted;

	@Column(name = "GuardianPhone")
	private String guardianPhoneEncrypted;

	@Column(name = "Relationship")
	private String relationship;

	@Enumerated(EnumType.STRING)
	@Column(name = "VerificationMethod")
	private GuardianVerification verificationMethod;

	@Column(name = "VerifiedAt")
	private Instant verifiedAt;

	@Column(name = "FollowUpRequired")
	private boolean followUpRequired;

	@Column(name = "ValidUntil")
	private Instant validUntil;
}
