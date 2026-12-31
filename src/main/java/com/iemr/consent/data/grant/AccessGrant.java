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

package com.iemr.consent.data.grant;

import java.time.Instant;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.TreeSet;

import com.iemr.consent.data.AuditColumns;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A doctor's time-limited access to a patient's data ({@code cm_access_grant}, AMRIT-DB V33). Only
 * approve, revoke and the withdrawal cascade change a row. {@code purposes} holds sorted, unique
 * purpose codes joined with commas.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "cm_access_grant")
public class AccessGrant extends AuditColumns {

	@Id
	@Column(name = "GrantID")
	private String grantId;

	@Column(name = "BeneficiaryRegID")
	private Long beneficiaryRegId;

	@Enumerated(EnumType.STRING)
	@Column(name = "GrantType")
	private GrantType grantType;

	@Column(name = "GranteeUserID")
	private Long granteeUserId;

	@Column(name = "GranteeName")
	private String granteeName;

	@Column(name = "GranteeFacilityID")
	private Integer granteeFacilityId;

	@Column(name = "Purposes")
	private String purposes;

	@Column(name = "Reason")
	private String reason;

	@Column(name = "Days")
	private Integer days;

	@Enumerated(EnumType.STRING)
	@Column(name = "Status")
	private GrantStatus status;

	@Column(name = "ValidUntil")
	private Instant validUntil;

	@Column(name = "ApprovedAt")
	private Instant approvedAt;

	@Column(name = "ApprovedBy")
	private Long approvedBy;

	@Column(name = "ApprovalMaskedPhone")
	private String approvalMaskedPhone;

	@Column(name = "RevokedAt")
	private Instant revokedAt;

	@Column(name = "ReviewedBy")
	private Long reviewedBy;

	@Enumerated(EnumType.STRING)
	@Column(name = "RevokeReason")
	private RevokeReason revokeReason;

	@Column(name = "RequestedBy")
	private Long requestedBy;

	@Column(name = "RequestKey")
	private String requestKey;

	@Column(name = "RequestHash")
	private String requestHash;

	/** @return the purpose codes, in stored (sorted) order */
	public List<String> purposeList() {
		return Arrays.asList(purposes.split(","));
	}

	/** Stores the codes sorted and without duplicates. */
	public void setPurposeList(Collection<String> codes) {
		this.purposes = String.join(",", new TreeSet<>(codes));
	}

	@Override
	public String toString() {
		return "AccessGrant[grantId=" + grantId + ", status=" + status + "]";
	}
}
