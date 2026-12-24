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

package com.iemr.consent.data.consent;

import java.time.Instant;

import com.iemr.consent.data.AuditColumns;
import com.iemr.consent.service.check.ConsentCheckEviction;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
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
 * The decision for one purpose within a consent event ({@code cm_consent_purpose}). The only
 * change ever made to a stored row is the supersede step ({@code IsCurrent}, {@code status});
 * {@code CurrentKey} is a database-generated column backing "one current decision per patient
 * and purpose". Carries the standard columns of {@link AuditColumns}: {@code CreatedBy} is the consent's creator,
 * and the supersede step sets {@code ModifiedBy} (feature 009).
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@EntityListeners(ConsentCheckEviction.class)
@Table(name = "cm_consent_purpose")
public class ConsentPurpose extends AuditColumns {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "ConsentPurposeID")
	private Long consentPurposeId;

	@Column(name = "ConsentID")
	private String consentId;

	@Column(name = "BeneficiaryRegID")
	private Long beneficiaryRegId;

	@Column(name = "PurposeCode")
	private String purposeCode;

	/** The {@code cm_purpose} version shown when the decision was taken (feature 016); empty on older rows. */
	@Column(name = "PurposeVersion")
	private Integer purposeVersion;

	@Enumerated(EnumType.STRING)
	@Column(name = "Decision")
	private Decision decision;

	@Enumerated(EnumType.STRING)
	@Column(name = "Status")
	private PurposeStatus status;

	@Column(name = "VersionNo")
	private Integer versionNo;

	@Column(name = "IsCurrent")
	private boolean current;

	@Column(name = "ValidUntil")
	private Instant validUntil;

	@Column(name = "CurrentKey", insertable = false, updatable = false)
	private String currentKey;
}
