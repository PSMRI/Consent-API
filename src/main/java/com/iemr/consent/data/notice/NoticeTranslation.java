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

package com.iemr.consent.data.notice;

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

/** Notice text in one language ({@code cm_notice_translation}); never logged. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "cm_notice_translation")
public class NoticeTranslation extends AuditColumns {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "TranslationID")
	private Long translationId;

	@Column(name = "NoticeVersionID")
	private Long noticeVersionId;

	@Column(name = "LanguageCode")
	private String languageCode;

	@Column(name = "LanguageName")
	private String languageName;

	@Column(name = "Body")
	private String body;

	@Column(name = "DataItems")
	private String dataItems;

	@Column(name = "Retention")
	private String retention;

	@Column(name = "Recipients")
	private String recipients;

	@Column(name = "WithdrawalInfo")
	private String withdrawalInfo;

	@Column(name = "GrievanceInfo")
	private String grievanceInfo;

	@Column(name = "TextHash")
	private String textHash;

	/**
	 * How {@link #textHash} was computed (feature 018): 1 = the six notice sections (older rows), 2 = also the
	 * patient declaration and the guardian message.
	 */
	@Column(name = "TextHashVersion")
	private int textHashVersion = 1;

	/** Recording of the consent message, relative to {@code consent.notice.audio-base-url}. */
	@Column(name = "AudioRef")
	private String audioRef;

	/** Recording of the patient declaration (feature 018). */
	@Column(name = "DeclarationAudioRef")
	private String declarationAudioRef;

	/** Recording of the guardian message (feature 018). */
	@Column(name = "RepresentativeDeclarationAudioRef")
	private String representativeDeclarationAudioRef;

	@Column(name = "AudioSHA256")
	private String audioSha256;

	@Column(name = "DeclarationAudioSHA256")
	private String declarationAudioSha256;

	@Column(name = "RepresentativeDeclarationAudioSHA256")
	private String representativeDeclarationAudioSha256;

	@Column(name = "HelplineScript")
	private String helplineScript;

	/** Patient declaration in this language; {@code null} = the app's default wording. */
	@Column(name = "Declaration")
	private String declaration;

	/** Guardian / representative declaration; {@code null} = use {@link #declaration}. */
	@Column(name = "RepresentativeDeclaration")
	private String representativeDeclaration;

	/** {@code true} when the text was produced by machine translation of the English version (feature 006). */
	@Column(name = "MachineTranslated")
	private boolean machineTranslated;

	/** For machine translations: the English version number they came from; otherwise {@code null}. */
	@Column(name = "SourceVersion")
	private Integer sourceVersion;
}
