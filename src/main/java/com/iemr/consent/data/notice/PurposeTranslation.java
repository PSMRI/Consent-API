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
 * A purpose's name and description in one language, for one purpose version ({@code cm_purpose_translation},
 * AMRIT-DB V46). English stays in {@code cm_purpose}. Written by Admin-API; read with the active notice.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "cm_purpose_translation")
public class PurposeTranslation extends AuditColumns {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "PurposeTranslationID")
	private Long purposeTranslationId;

	/** {@code cm_purpose.PurposeID}: one version of a purpose code. */
	@Column(name = "PurposeID")
	private Long purposeId;

	@Column(name = "PurposeCode")
	private String purposeCode;

	@Column(name = "LanguageCode")
	private String languageCode;

	@Column(name = "Name")
	private String name;

	@Column(name = "Description")
	private String description;
}
