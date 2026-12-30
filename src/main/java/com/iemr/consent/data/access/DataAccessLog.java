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

package com.iemr.consent.data.access;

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
<<<<<<< Updated upstream
 * One view, edit or print of a patient record, allowed or denied ({@code cm_data_access_log}, AMRIT-DB V47, feature
 * 022). Append-only: written once, never changed or deleted (database triggers refuse both). Central only.
=======
 * One view, edit or print of a patient record, allowed or denied ({@code cm_data_access_log}, AMRIT-DB V47).
 * Append-only: written once, never changed or deleted (database triggers refuse both). Central only.
>>>>>>> Stashed changes
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "cm_data_access_log")
public class DataAccessLog extends AuditColumns {

	/** Server order of arrival, returned to the app as {@code serverSeq}. */
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "DataAccessLogID")
	private Long dataAccessLogId;

	/** Made by the app; one row per user and client event ID. */
	@Column(name = "ClientEventID", updatable = false)
	private String clientEventId;

	@Column(name = "UserID", updatable = false)
	private Long userId;

	@Column(name = "BeneficiaryRegID", updatable = false)
	private Long beneficiaryRegId;

	@Column(name = "ServiceLine", updatable = false)
	private String serviceLine;

	@Column(name = "Screen", updatable = false)
	private String screen;

	@Enumerated(EnumType.STRING)
	@Column(name = "AccessAction", updatable = false)
	private AccessAction action;

	@Column(name = "PurposeCode", updatable = false)
	private String purposeCode;

	@Enumerated(EnumType.STRING)
	@Column(name = "Decision", updatable = false)
	private AccessDecision decision;

	@Column(name = "DenialReason", updatable = false)
	private String denialReason;

	/** Device or app time of the access. */
	@Column(name = "OccurredAt", updatable = false)
	private Instant occurredAt;

	@Column(name = "ServerReceivedAt", updatable = false)
	private Instant serverReceivedAt;

	@Column(name = "SourceIP", updatable = false)
	private String sourceIp;

	/** SHA-256 of the entry as sent, so a resend with other content is refused. */
	@Column(name = "RequestHash", updatable = false)
	private String requestHash;
}
