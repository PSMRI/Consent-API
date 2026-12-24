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
 * A language the active notice is published in (front-end API 2).
 *
 * @param languageCode e.g. {@code hi}
 * @param languageName e.g. {@code हिन्दी}
 * @param hasAudio      the notice has a recorded audio version
 * @param nativeName    name in its own script ({@code cm_language}, feature 018); the {@code languageName} when the
 *                      code is not in the language master
 * @param textDirection {@code LTR} or {@code RTL} ({@code cm_language}); {@code LTR} when not in the master
 */
public record NoticeLanguage(String languageCode, String languageName, boolean hasAudio, String nativeName,
		String textDirection) {
}
