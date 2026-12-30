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

package com.iemr.consent.data.notice;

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

/** A versioned notice for one context ({@code cm_notice}). */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "cm_notice")
public class Notice extends AuditColumns {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "NoticeVersionID")
	private Long noticeVersionId;

	@Column(name = "NoticeCode")
	private String noticeCode;

	@Column(name = "VersionNo")
	private Integer versionNo;

	@Enumerated(EnumType.STRING)
	@Column(name = "Context")
	private NoticeContext context;

	@Column(name = "IsMaterial")
	private boolean material;

	@Enumerated(EnumType.STRING)
	@Column(name = "Status")
	private NoticeStatus status;

	@Column(name = "ApprovedBy")
	private String approvedBy;

	@Column(name = "PublishedAt")
	private Instant publishedAt;

	/** {@code null} = central notice; otherwise the project that published it (feature 004). */
	@Column(name = "ProjectID")
	private Integer projectId;

	@Column(name = "GrievanceOfficerName")
	private String grievanceOfficerName;

	@Column(name = "GrievancePhone")
	private String grievancePhone;

	@Column(name = "GrievanceEmail")
	private String grievanceEmail;

	@Column(name = "GrievanceAddress")
	private String grievanceAddress;

	@Column(name = "GrievanceOfficeHours")
	private String grievanceOfficeHours;
}
