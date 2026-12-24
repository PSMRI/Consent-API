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

package com.iemr.consent.service.notice;

import java.util.Collections;
import java.util.Comparator;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.iemr.consent.config.ConsentProperties;
import com.iemr.consent.data.notice.Language;
import com.iemr.consent.data.notice.Notice;
import com.iemr.consent.data.notice.NoticeContext;
import com.iemr.consent.data.notice.NoticePurpose;
import com.iemr.consent.data.notice.NoticeStatus;
import com.iemr.consent.data.notice.NoticeTranslation;
import com.iemr.consent.data.notice.Purpose;
import com.iemr.consent.data.notice.PurposeTranslation;
import com.iemr.consent.model.notice.ActiveNotice;
import com.iemr.consent.model.notice.GrievanceContact;
import com.iemr.consent.model.notice.LanguageView;
import com.iemr.consent.model.notice.NoticeLanguage;
import com.iemr.consent.model.notice.NoticePurposeView;
import com.iemr.consent.repository.notice.LanguageRepository;
import com.iemr.consent.repository.notice.NoticePurposeRepository;
import com.iemr.consent.repository.notice.NoticeRepository;
import com.iemr.consent.repository.notice.NoticeTranslationRepository;
import com.iemr.consent.repository.notice.PurposeRepository;
import com.iemr.consent.repository.notice.PurposeTranslationRepository;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;

/**
 * Serves the active (highest PUBLISHED) notice of a context, in the language the patient chose,
 * with the purposes it covers: mandatory first, then display order (proposal §3.1 rule 4,
 * research R5). Draft and retired versions are never served (FR-003). Feature 018: languages carry their native
 * name and text direction from {@code cm_language}, the notice its declaration recordings, and purposes their name
 * and description in the notice language ({@code cm_purpose_translation}) when translated.
 */
@Service
@Transactional(readOnly = true)
public class NoticeServiceImpl implements NoticeService {

	private static final String ENGLISH = "en";

	private final NoticeRepository noticeRepository;

	private final NoticeTranslationRepository translationRepository;

	private final NoticePurposeRepository noticePurposeRepository;

	private final PurposeRepository purposeRepository;

	private final LanguageRepository languageRepository;

	private final PurposeTranslationRepository purposeTranslationRepository;

	private final String audioBaseUrl;

	public NoticeServiceImpl(NoticeRepository noticeRepository, NoticeTranslationRepository translationRepository,
			NoticePurposeRepository noticePurposeRepository, PurposeRepository purposeRepository,
			LanguageRepository languageRepository,
			PurposeTranslationRepository purposeTranslationRepository, ConsentProperties properties) {
		this.noticeRepository = noticeRepository;
		this.translationRepository = translationRepository;
		this.noticePurposeRepository = noticePurposeRepository;
		this.purposeRepository = purposeRepository;
		this.languageRepository = languageRepository;
		this.purposeTranslationRepository = purposeTranslationRepository;
		this.audioBaseUrl = properties.notice().audioBaseUrl();
	}

	@Override
	public List<NoticeLanguage> languages(NoticeContext context, Integer projectId) {
		Map<String, NoticeTranslation> byCode = new TreeMap<>();
		applicableNotice(context, projectId).ifPresent(n -> addLanguages(byCode, n));
		if (byCode.isEmpty()) {
			return List.of();
		}
		Map<String, Language> master = activeLanguages();
		return byCode.values().stream().map(t -> language(t, master.get(t.getLanguageCode()))).toList();
	}

	@Override
	public List<NoticeLanguage> languages(NoticeContext context, Integer projectId, Collection<String> configured) {
		List<NoticeLanguage> published = languages(context, projectId);
		if (configured == null || configured.isEmpty()) {
			return published;
		}
		return published.stream().filter(l -> configured.contains(l.languageCode())).toList();
	}

	@Override
	public ActiveNotice activeNotice(NoticeContext context, String languageCode, Integer projectId,
			String serviceLine) {
		Notice notice = applicableNotice(context, projectId)
				.orElseThrow(() -> new ConsentApiException(ErrorCode.NOT_FOUND));
		NoticeTranslation t = translation(notice.getNoticeVersionId(), languageCode)
				.orElseThrow(() -> new ConsentApiException(ErrorCode.NOT_FOUND));
		return view(notice, t, serviceLine);
	}

	private ActiveNotice view(Notice notice, NoticeTranslation t, String serviceLine) {
		List<Purpose> shown = purposesFor(notice, serviceLine);
		Map<Long, PurposeTranslation> names = purposeTranslations(shown, t.getLanguageCode());
		List<NoticePurposeView> purposes = shown.stream()
				.map(p -> purposeView(p, names.get(p.getPurposeId()))).toList();
		Language language = activeLanguages().get(t.getLanguageCode());
		return new ActiveNotice(notice.getNoticeVersionId(), t.getLanguageCode(), notice.getContext().name(),
				t.getBody(), t.getTextHash(), audioUrl(t.getAudioRef()), t.getDataItems(),
				t.getRetention(), t.getRecipients(), t.getWithdrawalInfo(), t.getGrievanceInfo(),
				purposes, t.getDeclaration(), t.getRepresentativeDeclaration(),
				GrievanceContact.from(notice), audioUrl(t.getDeclarationAudioRef()),
				audioUrl(t.getRepresentativeDeclarationAudioRef()), direction(language));
	}

	/** Purpose names in the notice language for the purpose versions shown; none for English (feature 018). */
	private Map<Long, PurposeTranslation> purposeTranslations(List<Purpose> shown, String languageCode) {
		if (ENGLISH.equals(languageCode) || shown.isEmpty()) {
			return Collections.emptyMap();
		}
		List<Long> ids = shown.stream().map(Purpose::getPurposeId).toList();
		return purposeTranslationRepository.findByPurposeIdInAndLanguageCodeAndDeletedFalse(ids, languageCode)
				.stream().collect(Collectors.toMap(PurposeTranslation::getPurposeId,
						Function.identity(), (a, b) -> a));
	}

	private void addLanguages(Map<String, NoticeTranslation> byCode, Notice notice) {
		Long id = notice.getNoticeVersionId();
		translationRepository.findByNoticeVersionIdAndDeletedFalseOrderByLanguageCodeAsc(id)
				.forEach(t -> byCode.put(t.getLanguageCode(), t));
	}

	/** Active languages of the master by code (feature 018). */
	private Map<String, Language> activeLanguages() {
		return languageRepository.findByActiveTrueAndDeletedFalseOrderByDisplayRankAsc().stream()
				.collect(Collectors.toMap(Language::getLanguageCode, Function.identity(), (a, b) -> a));
	}

	private static String direction(Language language) {
		return language == null ? Language.LTR : language.getTextDirection();
	}

	@Override
	public Optional<PublishedNotice> findPublished(Long noticeVersionId, String languageCode, String serviceLine) {
		return noticeRepository.findById(noticeVersionId)
				.filter(n -> n.getStatus() == NoticeStatus.PUBLISHED && !n.isDeleted())
				.flatMap(n -> translation(noticeVersionId, languageCode)
						.map(t -> new PublishedNotice(n, t, purposesFor(n, serviceLine))));
	}

	@Override
	public Optional<Notice> applicableNotice(NoticeContext context, Integer projectId) {
		return project(context, projectId).or(() -> central(context));
	}

	private Optional<NoticeTranslation> translation(Long noticeVersionId, String languageCode) {
		return translationRepository.findByNoticeVersionIdAndLanguageCodeAndDeletedFalse(noticeVersionId,
				languageCode);
	}

	private static NoticeLanguage language(NoticeTranslation t, Language master) {
		return new NoticeLanguage(t.getLanguageCode(), t.getLanguageName(), t.getAudioRef() != null,
				master == null ? t.getLanguageName() : master.getNativeName(), direction(master));
	}

	private Optional<Notice> central(NoticeContext context) {
		return noticeRepository
				.findFirstByContextAndProjectIdIsNullAndStatusAndDeletedFalseOrderByVersionNoDesc(
						context, NoticeStatus.PUBLISHED);
	}

	private Optional<Notice> project(NoticeContext context, Integer projectId) {
		if (projectId == null) {
			return Optional.empty();
		}
		return noticeRepository.findFirstByContextAndProjectIdAndStatusAndDeletedFalseOrderByVersionNoDesc(
				context, projectId, NoticeStatus.PUBLISHED);
	}

	@Override
	public List<Purpose> purposesFor(Notice notice, String serviceLine) {
		List<String> mapped = serviceLine == null || serviceLine.isBlank() ? List.of()
				: purposeRepository.findCodesForServiceLine(serviceLine.trim());
		if (mapped.isEmpty()) {
			return purposesOf(notice);
		}
		return latestByCode(purposeRepository.findByPurposeCodeInAndActiveTrueAndDeletedFalse(mapped)).values()
				.stream()
				.sorted(Comparator.comparing((Purpose p) -> !p.isMandatory())
						.thenComparing(Purpose::getPurposeCode))
				.toList();
	}

	/** The notice's purposes (latest active version of each), mandatory first, then display order. */
	private List<Purpose> purposesOf(Notice notice) {
		List<NoticePurpose> links = noticePurposeRepository
				.findByNoticeVersionIdAndDeletedFalseOrderByDisplayRankAsc(notice.getNoticeVersionId());
		Map<String, Integer> rank = links.stream().collect(
				Collectors.toMap(NoticePurpose::getPurposeCode, NoticePurpose::getDisplayRank));
		Map<String, Purpose> latest = latestByCode(
				purposeRepository.findByPurposeCodeInAndActiveTrueAndDeletedFalse(rank.keySet()));
		return latest.values().stream()
				.sorted(Comparator.comparing((Purpose p) -> !p.isMandatory())
						.thenComparing(p -> rank.get(p.getPurposeCode())))
				.toList();
	}

	private static Map<String, Purpose> latestByCode(List<Purpose> purposes) {
		return purposes.stream().collect(Collectors.toMap(Purpose::getPurposeCode, Function.identity(),
				(a, b) -> a.getVersion() >= b.getVersion() ? a : b));
	}

	@Override
	public List<NoticePurposeView> purposes() {
		return latestByCode(purposeRepository.findByActiveTrueAndDeletedFalse())
				.values().stream()
				.sorted(Comparator.comparing((Purpose p) -> !p.isMandatory()).thenComparing(Purpose::getPurposeId))
				.map(p -> purposeView(p, null)).toList();
	}

	@Override
	public List<LanguageView> languageMaster() {
		return languageRepository.findByActiveTrueAndDeletedFalseOrderByDisplayRankAsc().stream()
				.map(l -> new LanguageView(l.getLanguageCode(), l.getLanguageName(),
						l.getNativeName(), l.getScript(), l.getTextDirection(), l.isMandatory(),
						l.getDisplayRank()))
				.toList();
	}

	/** The purpose in English, or with the name and description of {@code translated} when there is one. */
	private static NoticePurposeView purposeView(Purpose p, PurposeTranslation translated) {
		String name = translated == null ? p.getName() : translated.getName();
		String description = translated == null ? p.getDescription() : translated.getDescription();
		return new NoticePurposeView(p.getPurposeCode(), name, description, p.isMandatory(),
				p.isWithdrawable(), p.getValidityDays());
	}

	private String audioUrl(String audioRef) {
		return audioRef == null || audioBaseUrl.isEmpty() ? null : audioBaseUrl + audioRef;
	}
}
