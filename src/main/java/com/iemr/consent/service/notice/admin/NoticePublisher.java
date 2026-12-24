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

package com.iemr.consent.service.notice.admin;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.iemr.consent.data.notice.Notice;
import com.iemr.consent.data.notice.NoticeContext;
import com.iemr.consent.data.notice.NoticeRequest;
import com.iemr.consent.data.notice.NoticeRequestAction;
import com.iemr.consent.data.notice.NoticeStatus;
import com.iemr.consent.data.notice.NoticeTranslation;
import com.iemr.consent.model.notice.admin.MessageEntry;
import com.iemr.consent.model.notice.admin.PublishRequest;
import com.iemr.consent.repository.notice.NoticeRepository;
import com.iemr.consent.repository.notice.NoticeRequestRepository;
import com.iemr.consent.repository.notice.NoticeTranslationRepository;
import com.iemr.consent.service.audit.AuditLogService;
import com.iemr.consent.utils.auth.AuthenticatedUser;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;

import jakarta.persistence.EntityManager;

/**
 * Publishes a project's draft (A8, feature 006, FR-006 to FR-009, research R5, R8). In one transaction the draft
 * becomes the published version (only if it is still a draft, FR-013), the previous version is retired, and the
 * publish is audited and recorded for replay. Any refusal changes nothing. {@code requireReconsent} only marks the
 * version material: re-consent is derived from it (C14); no consent row is written.
 * <p>
 * Feature 018: the draft is published in English and in every language saved from Admin-UI (Admin-API), as saved;
 * each must have its message and patient declaration. There is no machine translation. Before publishing, every row
 * of the draft gets the version 2 {@link NoticeTextHash}.
 */
@Service
public class NoticePublisher {

	private final NoticeRepository notices;

	private final NoticeTranslationRepository translations;

	private final NoticeRequestRepository requests;

	private final NoticeEntryMapper mapper;

	private final AuditLogService auditLog;

	private final EntityManager entityManager;

	private final Clock clock;

	public NoticePublisher(NoticeRepository notices, NoticeTranslationRepository translations,
			NoticeRequestRepository requests, NoticeEntryMapper mapper, AuditLogService auditLog,
			EntityManager entityManager, Clock clock) {
		this.notices = notices;
		this.translations = translations;
		this.requests = requests;
		this.mapper = mapper;
		this.auditLog = auditLog;
		this.entityManager = entityManager;
		this.clock = clock;
	}

	@Transactional
	public MessageEntry publish(Integer projectId, NoticeContext context, PublishRequest request, String requestKey,
			String requestHash, AuthenticatedUser user, String sourceIp) {
		NoticeRequest earlier = requests.findByActorUserIdAndRequestKey(user.userId(), requestKey).orElse(null);
		if (earlier != null) {
			if (!earlier.getRequestHash().equals(requestHash)) {
				throw new ConsentApiException(ErrorCode.STATE_CONFLICT);
			}
			return mapper.english(projectId, context);
		}
		Notice draft = notices.findFirstByProjectIdAndContextAndStatusAndDeletedFalse(projectId, context,
				NoticeStatus.DRAFT).orElseThrow(() -> refused("Save the message before publishing"));
		List<NoticeTranslation> rows = translations
				.findByNoticeVersionIdAndDeletedFalseOrderByLanguageCodeAsc(draft.getNoticeVersionId());
		checkTexts(rows);

		boolean material = Boolean.TRUE.equals(request.requireReconsent());
		Instant now = clock.instant();
		rehash(rows, user);
		if (notices.publishDraft(draft.getNoticeVersionId(), user.auditName(), now, material) == 0) {
			throw new ConsentApiException(ErrorCode.STALE_VERSION);
		}
		Set<String> published = new LinkedHashSet<>();
		published.add(NoticeEntryMapper.ENGLISH);
		rows.forEach(t -> published.add(t.getLanguageCode()));
		notices.retireOthers(projectId, context, draft.getNoticeVersionId(), user.auditName());
		auditLog.append(AuditLogService.NOTICE_PUBLISHED, null, null, summary(draft, published, material),
				"PUBLISHED", user.userId(), sourceIp);
		requests.save(NoticeAuthoringServiceImpl.record(user, requestKey, requestHash,
				NoticeRequestAction.PUBLISH, draft.getNoticeVersionId()));
		entityManager.flush();
		entityManager.refresh(draft);
		return mapper.english(projectId, context);
	}

	/**
	 * Checks that the English row exists with a declaration, and every other saved language has its message and
	 * patient declaration (feature 018).
	 */
	private static void checkTexts(List<NoticeTranslation> rows) {
		NoticeTranslation english = rows.stream()
				.filter(t -> NoticeEntryMapper.ENGLISH.equals(t.getLanguageCode())).findFirst()
				.orElseThrow(() -> refused("Save the message before publishing"));
		if (isBlank(english.getDeclaration())) {
			throw refused("Enter the patient declaration");
		}
		for (NoticeTranslation row : rows) {
			if (row != english && (isBlank(row.getBody()) || isBlank(row.getDeclaration()))) {
				throw refused("Enter the message and the patient declaration in "
						+ row.getLanguageCode());
			}
		}
	}

	/** Every saved language of the draft gets the version 2 hash of its final text (feature 018). */
	private void rehash(List<NoticeTranslation> rows, AuthenticatedUser user) {
		for (NoticeTranslation row : rows) {
			NoticeTextHash.apply(row);
			row.setModifiedBy(user.auditName());
		}
		translations.saveAll(rows);
	}

	private static boolean isBlank(String value) {
		return value == null || value.isBlank();
	}

	private static String summary(Notice draft, Set<String> languages, boolean material) {
		String langs = String.join(",", languages);
		return "notice:" + draft.getNoticeVersionId() + ";project:" + draft.getProjectId() + ";context:"
				+ draft.getContext() + ";v:" + draft.getVersionNo() + ";langs:" + langs
				+ ";material:" + material;
	}

	private static ConsentApiException refused(String message) {
		return new ConsentApiException(ErrorCode.BUSINESS_RULE_VIOLATION, message);
	}
}
