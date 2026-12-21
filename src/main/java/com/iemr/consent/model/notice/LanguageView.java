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

package com.iemr.consent.model.notice;

/**
 * A language of the consent language master (API 23, feature 018).
 *
 * @param languageCode  ISO 639 code, e.g. {@code hi}
 * @param languageName  English name, e.g. {@code Hindi}
 * @param nativeName    name in its own script, e.g. {@code हिन्दी}
 * @param script        writing system, e.g. {@code Devanagari}
 * @param textDirection {@code LTR} or {@code RTL}
 * @param mandatory     always in every project ({@code en}, {@code hi})
 * @param displayRank   order to list it in
 */
public record LanguageView(String languageCode, String languageName, String nativeName, String script,
		String textDirection, boolean mandatory, Integer displayRank) {
}
