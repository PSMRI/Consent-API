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

package com.iemr.consent.model.notice.admin;

import com.iemr.consent.data.notice.NoticeContext;

/**
 * One project, context and language of the Admin "Consent message" tab (A6, feature 006).
 *
 * @param draft     the English draft, or {@code null} (only English has drafts)
 * @param published the published text in this language, or {@code null} when never published
 */
public record MessageEntry(Integer projectId, NoticeContext context, String languageCode, DraftView draft,
		PublishedView published) {
}
