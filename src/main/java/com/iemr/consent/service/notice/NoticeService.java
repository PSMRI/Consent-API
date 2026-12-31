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

package com.iemr.consent.service.notice;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.iemr.consent.data.notice.Notice;
import com.iemr.consent.data.notice.NoticeContext;
import com.iemr.consent.data.notice.Purpose;
import com.iemr.consent.model.notice.ActiveNotice;
import com.iemr.consent.model.notice.LanguageView;
import com.iemr.consent.model.notice.NoticeLanguage;
import com.iemr.consent.model.notice.NoticePurposeView;

/** Published notices. */
public interface NoticeService {

	/**
	 * Languages of the notice that applies ({@link #applicableNotice}): the project's own published notice when it
	 * has one, otherwise the central notice; never a mix of both. Empty when none is published.
	 */
	List<NoticeLanguage> languages(NoticeContext context, Integer projectId);

	/**
	 * {@link #languages(NoticeContext, Integer)}, keeping only the codes in {@code configured}: the project's
	 * configured languages (Common-API {@code fetchConsentConfig}). {@code null} or empty = no filter.
	 */
	List<NoticeLanguage> languages(NoticeContext context, Integer projectId, Collection<String> configured);

	/**
	 * The notice that applies ({@link #applicableNotice}) in that language: a project with its own published notice
	 * never falls back to the central text of another language. {@code NOT_FOUND} when there is no
	 * notice or it is not published in that language. Its purposes are those of {@link #purposesFor(Notice, String)}.
	 */
	ActiveNotice activeNotice(NoticeContext context, String languageCode, Integer projectId, String serviceLine);

	/**
	 * A notice version for a save, only if it is still published and has this language, with the purposes of
	 * {@link #purposesFor(Notice, String)}.
	 */
	Optional<PublishedNotice> findPublished(Long noticeVersionId, String languageCode, String serviceLine);

	/**
	 * The purposes a consent screen shows (latest active version of each), mandatory first: those
	 * mapped to the service line in Admin-UI ({@code cm_purpose_serviceline}); the notice's own purposes only when
	 * no service line is given or none is mapped to it yet, so screens not yet sending one keep working.
	 */
	List<Purpose> purposesFor(Notice notice, String serviceLine);

	/**
	 * The latest published notice of the project for the context, else the latest published central notice;
	 * empty when neither exists. Same rule as the active notice, without a language.
	 */
	Optional<Notice> applicableNotice(NoticeContext context, Integer projectId);

	/**
	 * Every active purpose (the latest version of each), mandatory first, then in the order they were added:
	 * what a project may choose for its consent configuration and its own notice, whether or not a
	 * central notice covers it (for example the TM purpose {@code P-TELE}).
	 */
	List<NoticePurposeView> purposes();

	/** Every active language of the consent language master, in display order. */
	List<LanguageView> languageMaster();
}
