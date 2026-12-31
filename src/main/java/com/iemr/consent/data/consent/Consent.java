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
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One consent event ({@code cm_consent}). Append-only: the service only ever inserts rows
 * (constitution IX, proposal §5). Carries the standard columns of {@link AuditColumns}; {@code CreatedBy} is the
 * user who saved it and {@code Deleted} stays false (feature 009).
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "cm_consent")
public class Consent extends AuditColumns {

	@Id
	@Column(name = "ConsentID")
	private String consentId;

	@Column(name = "BeneficiaryRegID")
	private Long beneficiaryRegId;

	@Enumerated(EnumType.STRING)
	@Column(name = "EventType")
	private EventType eventType;

	@Enumerated(EnumType.STRING)
	@Column(name = "ConsentingParty")
	private ConsentingParty consentingParty;

	@Column(name = "NoticeVersionID")
	private Long noticeVersionId;

	@Column(name = "LanguageCode")
	private String languageCode;

	@Column(name = "TextHash")
	private String textHash;

	@Enumerated(EnumType.STRING)
	@Column(name = "Channel")
	private Channel channel;

	@Enumerated(EnumType.STRING)
	@Column(name = "Mode")
	private ConsentMode mode;

	@Column(name = "CapturedBy")
	private Long capturedBy;

	@Column(name = "ProviderServiceMapID")
	private Integer providerServiceMapId;

	@Column(name = "FacilityID")
	private Integer facilityId;

	@Column(name = "ServicePointID")
	private Integer servicePointId;

	@Column(name = "ServiceLine")
	private String serviceLine;

	@Column(name = "DeviceID")
	private String deviceId;

	@Column(name = "CallID")
	private String callId;

	@Column(name = "CapturedAt")
	private Instant capturedAt;

	@Column(name = "ServerReceivedAt")
	private Instant serverReceivedAt;

	@Column(name = "CaptureTimeFlagged")
	private boolean captureTimeFlagged;

	@Enumerated(EnumType.STRING)
	@Column(name = "SyncStatus")
	private SyncStatus syncStatus;

	@Column(name = "ProjectID")
	private Integer projectId;

	@Column(name = "ConfigVersion")
	private Integer configVersion;

	@Column(name = "RequestKey")
	private String requestKey;

	@Column(name = "RequestHash")
	private String requestHash;

	/** WITHDRAWAL events: the reason code chosen (V39); null on other events. */
	@Column(name = "WithdrawalReason")
	private String withdrawalReason;

	/** WITHDRAWAL events: the remarks, encrypted with {@code FieldEncryptor} (V39); null when none. */
	@Column(name = "WithdrawalRemarks")
	private String withdrawalRemarksEncrypted;
}
