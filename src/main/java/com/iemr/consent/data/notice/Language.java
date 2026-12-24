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

/**
 * A language a consent notice can be shown in ({@code cm_language}, AMRIT-DB V46, feature 018): English and the 22
 * scheduled languages; {@code en} and {@code hi} are mandatory in every project. Written by Admin-API seed data only.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "cm_language")
public class Language extends AuditColumns {

	/** Text direction of most scripts. */
	public static final String LTR = "LTR";

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "LanguageID")
	private Long languageId;

	/** ISO 639 code used by every consent API ({@code en}, {@code hi}, {@code kok}). */
	@Column(name = "LanguageCode")
	private String languageCode;

	/** English name. */
	@Column(name = "LanguageName")
	private String languageName;

	@Column(name = "NativeName")
	private String nativeName;

	@Column(name = "Script")
	private String script;

	/** {@code LTR} or {@code RTL} (Urdu, Kashmiri, Sindhi). */
	@Column(name = "TextDirection")
	private String textDirection;

	@Column(name = "IsMandatory")
	private boolean mandatory;

	@Column(name = "DisplayRank")
	private Integer displayRank;

	@Column(name = "IsActive")
	private boolean active;
}
