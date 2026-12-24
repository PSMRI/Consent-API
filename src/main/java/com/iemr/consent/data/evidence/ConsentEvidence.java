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

package com.iemr.consent.data.evidence;

import java.math.BigDecimal;
import java.time.Instant;

import com.iemr.consent.data.AuditColumns;
import com.iemr.consent.data.consent.DeclarationWording;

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
 * A proof file or proof detail ({@code cm_consent_evidence}). Files are stored encrypted outside
 * the database; the row keeps the reference and SHA-256. {@code ConsentID} is set once, when a
 * save links the evidence. {@code WitnessName} holds {@code FieldEncryptor} output.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "cm_consent_evidence")
public class ConsentEvidence extends AuditColumns {

	@Id
	@Column(name = "EvidenceID")
	private String evidenceId;

	@Column(name = "ConsentID")
	private String consentId;

	@Enumerated(EnumType.STRING)
	@Column(name = "Type")
	private EvidenceType type;

	@Column(name = "FileRef")
	private String fileRef;

	@Column(name = "SHA256")
	private String sha256;

	@Column(name = "ContentType")
	private String contentType;

	@Column(name = "SizeBytes")
	private Long sizeBytes;

	@Column(name = "DurationSec")
	private BigDecimal durationSec;

	@Column(name = "WitnessName")
	private String witnessNameEncrypted;

	@Column(name = "WitnessRelationship")
	private String witnessRelationship;

	@Column(name = "OTPStatus")
	private String otpStatus;

	@Column(name = "MaskedPhone")
	private String maskedPhone;

	@Column(name = "CallID")
	private String callId;

	@Column(name = "UploadedBy")
	private Long uploadedBy;

	@Column(name = "RequestKey")
	private String requestKey;

	@Column(name = "RequestHash")
	private String requestHash;

	@Column(name = "CreatedAt")
	private Instant createdAt;

	/** Declaration agreed to (type DECLARATION only); a generic statement, not personal data. */
	@Column(name = "DeclarationText")
	private String declarationText;

	@Enumerated(EnumType.STRING)
	@Column(name = "DeclarationWording")
	private DeclarationWording declarationWording;

	/** {@code true} when no declaration was published and the app's default wording was stored. */
	@Column(name = "DeclarationAppDefault")
	private Boolean declarationAppDefault;

	/** Van only (feature 011): the file has reached central. Not uploaded with the row. */
	/** AUDIO_PLAYBACK: which recording was played (feature 019). */
	@Enumerated(EnumType.STRING)
	@Column(name = "AudioType")
	private AudioType audioType;

	/** AUDIO_PLAYBACK: device time play started. */
	@Column(name = "PlaybackStartedAt")
	private Instant playbackStartedAt;

	/** AUDIO_PLAYBACK: device time play stopped or ended. */
	@Column(name = "PlaybackEndedAt")
	private Instant playbackEndedAt;

	/** AUDIO_PLAYBACK: {@code true} when the recording played to its end. */
	@Column(name = "PlayedToEnd")
	private Boolean playedToEnd;

	@Column(name = "FilePushed", insertable = false, updatable = false)
	private Boolean filePushed;

	/** Van only: when the file reached central. */
	@Column(name = "FilePushedDate", insertable = false, updatable = false)
	private Instant filePushedDate;

	/** Van only: why the last push failed (an error code or exception class name, never personal data). */
	@Column(name = "FilePushFailureReason", insertable = false, updatable = false)
	private String filePushFailureReason;
}
