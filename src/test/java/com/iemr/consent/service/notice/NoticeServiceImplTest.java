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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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
import com.iemr.consent.support.ConsentFixtures;
import com.iemr.consent.support.TestFixtures;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;

class NoticeServiceImplTest {

	private static final long ID = ConsentFixtures.NOTICE_ID;

	private NoticeRepository notices;

	private NoticeTranslationRepository translations;

	private NoticePurposeRepository links;

	private PurposeRepository purposes;

	private LanguageRepository languages;

	private PurposeTranslationRepository purposeNames;

	private NoticeServiceImpl service;

	@BeforeEach
	void setUp() {
		notices = mock(NoticeRepository.class);
		translations = mock(NoticeTranslationRepository.class);
		links = mock(NoticePurposeRepository.class);
		purposes = mock(PurposeRepository.class);
		languages = mock(LanguageRepository.class);
		purposeNames = mock(PurposeTranslationRepository.class);
		when(languages.findByActiveTrueAndDeletedFalseOrderByDisplayRankAsc()).thenReturn(List.of(
				language("en", "English", "English", "LTR", true, 1), language("hi", "Hindi", "हिन्दी", "LTR", true, 2),
				language("ur", "Urdu", "اردو", "RTL", false, 23)));
		service = service("https://audio/");
		Notice notice = ConsentFixtures.notice(NoticeStatus.PUBLISHED);
		when(notices.findFirstByContextAndProjectIdIsNullAndStatusAndDeletedFalseOrderByVersionNoDesc(NoticeContext.REGISTRATION,
				NoticeStatus.PUBLISHED)).thenReturn(Optional.of(notice));
		when(notices.findById(ID)).thenReturn(Optional.of(notice));
		when(links.findByNoticeVersionIdAndDeletedFalseOrderByDisplayRankAsc(ID))
				.thenReturn(List.of(link("P-REM", 1), link("P-RES", 2), link("P-REG", 3)));
		when(purposes.findByPurposeCodeInAndActiveTrueAndDeletedFalse(any())).thenReturn(List.of(
				ConsentFixtures.purpose("P-REM", false, 365, 1), ConsentFixtures.purpose("P-REM", false, 180, 2),
				ConsentFixtures.purpose("P-REM", false, 90, 1),
				ConsentFixtures.purpose("P-RES", false, null, 1), ConsentFixtures.purpose("P-REG", true, null, 1)));
	}

	private NoticeServiceImpl service(String audioBase) {
		return new NoticeServiceImpl(notices, translations, links, purposes, languages, purposeNames,
				TestFixtures.consentProperties(1048576L, TestFixtures.STORAGE_DIR, audioBase));
	}

	private static Language language(String code, String name, String nativeName, String direction,
			boolean mandatory, int rank) {
		Language l = new Language();
		l.setLanguageCode(code);
		l.setLanguageName(name);
		l.setNativeName(nativeName);
		l.setScript("script-" + code);
		l.setTextDirection(direction);
		l.setMandatory(mandatory);
		l.setDisplayRank(rank);
		l.setActive(true);
		return l;
	}

	private static NoticePurpose link(String code, int rank) {
		NoticePurpose link = new NoticePurpose();
		link.setNoticeVersionId(ID);
		link.setPurposeCode(code);
		link.setDisplayRank(rank);
		return link;
	}

	@Test
	void serviceLineMappingDecidesThePurposesShown() {
		when(translations.findByNoticeVersionIdAndLanguageCodeAndDeletedFalse(ID, "en"))
				.thenReturn(Optional.of(ConsentFixtures.translation("en", null)));
		when(purposes.findCodesForServiceLine("TM")).thenReturn(List.of("P-TELE", "P-CARE", "P-OLD"));
		when(purposes.findByPurposeCodeInAndActiveTrueAndDeletedFalse(List.of("P-TELE", "P-CARE", "P-OLD")))
				.thenReturn(List.of(ConsentFixtures.purpose("P-TELE", false, 365, 1),
						ConsentFixtures.purpose("P-TELE", false, 180, 2), ConsentFixtures.purpose("P-CARE", true, null, 1)));

		ActiveNotice notice = service.activeNotice(NoticeContext.REGISTRATION, "en", null, " TM ");

		assertThat(notice.noticeVersionId()).isEqualTo(ID);
		assertThat(notice.purposes()).extracting("purposeCode").containsExactly("P-CARE", "P-TELE");
		assertThat(notice.purposes()).extracting("validityDays").containsExactly(null, 180);
		verify(links, never()).findByNoticeVersionIdAndDeletedFalseOrderByDisplayRankAsc(any());
	}

	@Test
	void serviceLineWithoutMappingOrBlankUsesTheNoticePurposes() {
		Notice notice = ConsentFixtures.notice(NoticeStatus.PUBLISHED);
		when(purposes.findCodesForServiceLine("HWC")).thenReturn(List.of());

		assertThat(service.purposesFor(notice, "HWC")).extracting("purposeCode")
				.containsExactly("P-REG", "P-REM", "P-RES");
		assertThat(service.purposesFor(notice, "  ")).extracting("purposeCode")
				.containsExactly("P-REG", "P-REM", "P-RES");
		verify(purposes).findCodesForServiceLine("HWC");
		verify(purposes, never()).findCodesForServiceLine("  ");
	}

	@Test
	void findPublishedUsesTheServiceLinePurposes() {
		when(translations.findByNoticeVersionIdAndLanguageCodeAndDeletedFalse(ID, "hi"))
				.thenReturn(Optional.of(ConsentFixtures.translation("hi", null)));
		when(purposes.findCodesForServiceLine("MMU")).thenReturn(List.of("P-NCD"));
		when(purposes.findByPurposeCodeInAndActiveTrueAndDeletedFalse(List.of("P-NCD")))
				.thenReturn(List.of(ConsentFixtures.purpose("P-NCD", false, null, 3)));

		assertThat(service.findPublished(ID, "hi", "MMU")).get().extracting(PublishedNotice::purposes)
				.asList().extracting("purposeCode", "version").containsExactly(tuple("P-NCD", 3));
	}

	@Test
	void languagesOfTheActiveNoticeWithAudioFlag() {
		when(translations.findByNoticeVersionIdAndDeletedFalseOrderByLanguageCodeAsc(ID)).thenReturn(
				List.of(ConsentFixtures.translation("en", "a.mp3"), ConsentFixtures.translation("hi", null)));

		assertThat(service.languages(NoticeContext.REGISTRATION, null)).containsExactly(
				new NoticeLanguage("en", "name-en", true, "English", "LTR"),
				new NoticeLanguage("hi", "name-hi", false, "हिन्दी", "LTR"));
	}

	@Test
	void noPublishedNoticeMeansNoLanguagesAndNotFound() {
		assertThat(service.languages(NoticeContext.REVISIT, null)).isEmpty();
		assertThatThrownBy(() -> service.activeNotice(NoticeContext.REVISIT, "hi", null, null))
				.isInstanceOf(ConsentApiException.class).extracting("errorCode").isEqualTo(ErrorCode.NOT_FOUND);
	}

	@Test
	void activeNoticeHasEverySectionAndMandatoryPurposesFirst() {
		when(translations.findByNoticeVersionIdAndLanguageCodeAndDeletedFalse(ID, "en"))
				.thenReturn(Optional.of(ConsentFixtures.translation("en", "a.mp3")));

		ActiveNotice notice = service.activeNotice(NoticeContext.REGISTRATION, "en", null, null);

		assertThat(notice.noticeVersionId()).isEqualTo(ID);
		assertThat(notice.context()).isEqualTo("REGISTRATION");
		assertThat(notice.textHash()).isEqualTo(ConsentFixtures.TEXT_HASH);
		assertThat(notice.audioUrl()).isEqualTo("https://audio/a.mp3");
		assertThat(List.of(notice.dataItems(), notice.retention(), notice.recipients(), notice.withdrawalInfo(),
				notice.grievanceInfo())).containsExactly("items", "retention", "recipients", "withdraw", "grievance");
		assertThat(notice.purposes()).extracting("purposeCode").containsExactly("P-REG", "P-REM", "P-RES");
		assertThat(notice.purposes().get(1).validityDays()).as("latest purpose version").isEqualTo(180);
		assertThat(notice.toString()).doesNotContain("notice body");
		assertThat(notice.declaration()).isNull();
		assertThat(notice.representativeDeclaration()).isNull();
		assertThat(notice.grievance()).as("no grievance_* column set").isNull();
		assertThat(notice.declarationAudioUrl()).isNull();
		assertThat(notice.representativeDeclarationAudioUrl()).isNull();
		assertThat(notice.textDirection()).isEqualTo("LTR");
		assertThat(notice.purposes().get(0).name()).isEqualTo("name P-REG");
		verify(purposeNames, never()).findByPurposeIdInAndLanguageCodeAndDeletedFalse(any(), any());
	}

	@Test
	@DisplayName("018: declaration recordings, text direction and purpose names in the notice language")
	void languageDetailsOfTheNotice() {
		NoticeTranslation urdu = ConsentFixtures.translation("ur", "ur/msg.mp3");
		urdu.setDeclarationAudioRef("ur/decl.mp3");
		urdu.setRepresentativeDeclarationAudioRef("ur/guardian.mp3");
		when(translations.findByNoticeVersionIdAndLanguageCodeAndDeletedFalse(ID, "ur")).thenReturn(Optional.of(urdu));
		Purpose reg = ConsentFixtures.purpose("P-REG", true, null, 1);
		reg.setPurposeId(1L);
		Purpose rem = ConsentFixtures.purpose("P-REM", false, 365, 2);
		rem.setPurposeId(9L);
		when(purposes.findByPurposeCodeInAndActiveTrueAndDeletedFalse(any())).thenReturn(List.of(reg, rem));
		PurposeTranslation regUr = new PurposeTranslation();
		regUr.setPurposeId(1L);
		regUr.setName("رجسٹریشن");
		regUr.setDescription("ریکارڈ");
		PurposeTranslation duplicate = new PurposeTranslation();
		duplicate.setPurposeId(1L);
		duplicate.setName("other");
		when(purposeNames.findByPurposeIdInAndLanguageCodeAndDeletedFalse(List.of(1L, 9L), "ur"))
				.thenReturn(List.of(regUr, duplicate));

		ActiveNotice notice = service.activeNotice(NoticeContext.REGISTRATION, "ur", null, null);

		assertThat(notice.audioUrl()).isEqualTo("https://audio/ur/msg.mp3");
		assertThat(notice.declarationAudioUrl()).isEqualTo("https://audio/ur/decl.mp3");
		assertThat(notice.representativeDeclarationAudioUrl()).isEqualTo("https://audio/ur/guardian.mp3");
		assertThat(notice.textDirection()).isEqualTo("RTL");
		assertThat(notice.purposes().get(0)).isEqualTo(new NoticePurposeView("P-REG", "رجسٹریشن", "ریکارڈ", true,
				false, null));
		assertThat(notice.purposes().get(1).name()).as("not translated: English").isEqualTo("name P-REM");
		assertThat(notice.purposes().get(1).description()).isEqualTo("desc P-REM");
	}

	@Test
	@DisplayName("018: a language missing from cm_language is LTR; a notice without purposes reads no names")
	void languageNotInTheMasterAndNoPurposes() {
		when(translations.findByNoticeVersionIdAndLanguageCodeAndDeletedFalse(ID, "kn"))
				.thenReturn(Optional.of(ConsentFixtures.translation("kn", null)));
		when(links.findByNoticeVersionIdAndDeletedFalseOrderByDisplayRankAsc(ID)).thenReturn(List.of());
		when(purposes.findByPurposeCodeInAndActiveTrueAndDeletedFalse(any())).thenReturn(List.of());

		ActiveNotice notice = service.activeNotice(NoticeContext.REGISTRATION, "kn", null, null);

		assertThat(notice.textDirection()).isEqualTo("LTR");
		assertThat(notice.purposes()).isEmpty();
		verify(purposeNames, never()).findByPurposeIdInAndLanguageCodeAndDeletedFalse(any(), any());
	}

	@Test
	@DisplayName("018, API 23: the active languages in display order")
	void languageMasterListsTheActiveLanguages() {
		assertThat(service.languageMaster()).containsExactly(
				new LanguageView("en", "English", "English", "script-en", "LTR", true, 1),
				new LanguageView("hi", "Hindi", "हिन्दी", "script-hi", "LTR", true, 2),
				new LanguageView("ur", "Urdu", "اردو", "script-ur", "RTL", false, 23));
	}

	@Test
	void audioUrlIsNullWithoutRefOrBaseUrl() {
		when(translations.findByNoticeVersionIdAndLanguageCodeAndDeletedFalse(ID, "hi"))
				.thenReturn(Optional.of(ConsentFixtures.translation("hi", null)));
		when(translations.findByNoticeVersionIdAndLanguageCodeAndDeletedFalse(ID, "en"))
				.thenReturn(Optional.of(ConsentFixtures.translation("en", "a.mp3")));

		assertThat(service.activeNotice(NoticeContext.REGISTRATION, "hi", null, null).audioUrl()).isNull();
		assertThat(service("").activeNotice(NoticeContext.REGISTRATION, "en", null, null).audioUrl()).isNull();
	}

	@Test
	void unknownLanguageIsNotFound() {
		assertThatThrownBy(() -> service.activeNotice(NoticeContext.REGISTRATION, "xx", null, null))
				.isInstanceOf(ConsentApiException.class).extracting("errorCode").isEqualTo(ErrorCode.NOT_FOUND);
	}

	@Test
	void findPublishedOnlyForPublishedNoticesInThatLanguage() {
		when(translations.findByNoticeVersionIdAndLanguageCodeAndDeletedFalse(ID, "hi"))
				.thenReturn(Optional.of(ConsentFixtures.translation("hi", null)));

		PublishedNotice found = service.findPublished(ID, "hi", null).orElseThrow();
		assertThat(found.purposes()).extracting("purposeCode").containsExactly("P-REG", "P-REM", "P-RES");
		assertThat(service.findPublished(ID, "xx", null)).isEmpty();
		assertThat(service.findPublished(99L, "hi", null)).isEmpty();

		Notice retired = ConsentFixtures.notice(NoticeStatus.RETIRED);
		Notice deleted = ConsentFixtures.notice(NoticeStatus.PUBLISHED);
		deleted.setDeleted(true);
		when(notices.findById(ID)).thenReturn(Optional.of(retired), Optional.of(deleted));
		assertThat(service.findPublished(ID, "hi", null)).isEmpty();
		assertThat(service.findPublished(ID, "hi", null)).isEmpty();
		assertThat(Set.of(NoticeStatus.values())).contains(NoticeStatus.DRAFT);
	}

	private static final long PROJECT_NOTICE_ID = 77L;

	private Notice projectNotice() {
		Notice notice = ConsentFixtures.notice(NoticeStatus.PUBLISHED);
		notice.setNoticeVersionId(PROJECT_NOTICE_ID);
		notice.setNoticeCode("MMU-REGISTRATION-P3");
		notice.setProjectId(3);
		notice.setGrievanceOfficerName("Officer");
		when(notices.findFirstByContextAndProjectIdAndStatusAndDeletedFalseOrderByVersionNoDesc(
				NoticeContext.REGISTRATION, 3, NoticeStatus.PUBLISHED)).thenReturn(Optional.of(notice));
		when(links.findByNoticeVersionIdAndDeletedFalseOrderByDisplayRankAsc(PROJECT_NOTICE_ID))
				.thenReturn(List.of(link("P-REG", 1)));
		when(purposes.findByPurposeCodeInAndActiveTrueAndDeletedFalse(Set.of("P-REG")))
				.thenReturn(List.of(ConsentFixtures.purpose("P-REG", true, null, 1)));
		return notice;
	}

	private static NoticeTranslation projectTranslation(String lang, String audioRef) {
		NoticeTranslation t = ConsentFixtures.translation(lang, audioRef);
		t.setNoticeVersionId(PROJECT_NOTICE_ID);
		t.setLanguageName("project-" + lang);
		t.setDeclaration("I agree (project)");
		t.setRepresentativeDeclaration("We agree for the patient (project)");
		return t;
	}

	@Test
	@DisplayName("US1: the project's notice in that language, with its declarations and grievance contact")
	void projectNoticeWhenPublishedInTheLanguage() {
		Notice project = projectNotice();
		project.setGrievancePhone("1800");
		project.setGrievanceEmail("g@example.org");
		project.setGrievanceAddress("Office");
		project.setGrievanceOfficeHours("10-5");
		when(translations.findByNoticeVersionIdAndLanguageCodeAndDeletedFalse(PROJECT_NOTICE_ID, "hi"))
				.thenReturn(Optional.of(projectTranslation("hi", null)));

		ActiveNotice notice = service.activeNotice(NoticeContext.REGISTRATION, "hi", 3, null);

		assertThat(notice.noticeVersionId()).isEqualTo(PROJECT_NOTICE_ID);
		assertThat(notice.purposes()).extracting("purposeCode").containsExactly("P-REG");
		assertThat(notice.declaration()).isEqualTo("I agree (project)");
		assertThat(notice.representativeDeclaration()).isEqualTo("We agree for the patient (project)");
		assertThat(notice.grievance()).isEqualTo(new GrievanceContact("Officer", "1800", "g@example.org", "Office",
				"10-5"));
	}

	@Test
	@DisplayName("Feature 006, FR-005: a project draft is never served; only published notices are read")
	void projectDraftIsNeverServed() {
		Notice draft = ConsentFixtures.notice(NoticeStatus.DRAFT);
		draft.setNoticeVersionId(PROJECT_NOTICE_ID);
		draft.setProjectId(3);
		when(notices.findById(PROJECT_NOTICE_ID)).thenReturn(Optional.of(draft));
		when(translations.findByNoticeVersionIdAndLanguageCodeAndDeletedFalse(PROJECT_NOTICE_ID, "hi"))
				.thenReturn(Optional.of(projectTranslation("hi", null)));
		when(translations.findByNoticeVersionIdAndLanguageCodeAndDeletedFalse(ID, "hi"))
				.thenReturn(Optional.of(ConsentFixtures.translation("hi", null)));

		assertThat(service.findPublished(PROJECT_NOTICE_ID, "hi", null)).isEmpty();
		assertThat(service.activeNotice(NoticeContext.REGISTRATION, "hi", 3, null).noticeVersionId()).isEqualTo(ID);
		verify(notices, never()).findFirstByContextAndProjectIdAndStatusAndDeletedFalseOrderByVersionNoDesc(
				NoticeContext.REGISTRATION, 3, NoticeStatus.DRAFT);
	}

	@Test
	@DisplayName("018: the central notice only for a project without its own; never central text for a project that has one")
	void centralOnlyWithoutAProjectNotice() {
		projectNotice();
		when(translations.findByNoticeVersionIdAndLanguageCodeAndDeletedFalse(ID, "kn"))
				.thenReturn(Optional.of(ConsentFixtures.translation("kn", null)));

		assertThat(service.activeNotice(NoticeContext.REGISTRATION, "kn", 5, null).noticeVersionId()).isEqualTo(ID);
		assertThat(service.activeNotice(NoticeContext.REGISTRATION, "kn", null, null).noticeVersionId()).isEqualTo(ID);
		assertThatThrownBy(() -> service.activeNotice(NoticeContext.REGISTRATION, "kn", 3, null))
				.as("project 3 has its own notice, not in kn").isInstanceOf(ConsentApiException.class)
				.extracting("errorCode").isEqualTo(ErrorCode.NOT_FOUND);
		assertThatThrownBy(() -> service.activeNotice(NoticeContext.REGISTRATION, "xx", 3, null))
				.isInstanceOf(ConsentApiException.class).extracting("errorCode").isEqualTo(ErrorCode.NOT_FOUND);
	}

	@Test
	@DisplayName("Feature 010: the applicable notice is the project's published notice, else the central one")
	void applicableNoticePrefersThePublishedProjectNotice() {
		projectNotice();

		assertThat(service.applicableNotice(NoticeContext.REGISTRATION, 3)).get()
				.extracting(Notice::getNoticeVersionId).isEqualTo(PROJECT_NOTICE_ID);
		assertThat(service.applicableNotice(NoticeContext.REGISTRATION, 5)).get()
				.extracting(Notice::getNoticeVersionId).isEqualTo(ID);
		assertThat(service.applicableNotice(NoticeContext.REGISTRATION, null)).get()
				.extracting(Notice::getNoticeVersionId).isEqualTo(ID);
		verify(notices, never()).findFirstByContextAndProjectIdAndStatusAndDeletedFalseOrderByVersionNoDesc(
				NoticeContext.REGISTRATION, null, NoticeStatus.PUBLISHED);
		assertThat(service.applicableNotice(NoticeContext.REVISIT, 3)).isEmpty();
	}

	@Test
	@DisplayName("US1: grievance contact is present when any one of its fields is set")
	void grievanceWithOnlySomeFields() {
		Notice notice = ConsentFixtures.notice(NoticeStatus.PUBLISHED);
		notice.setGrievanceEmail("g@example.org");
		when(notices.findFirstByContextAndProjectIdIsNullAndStatusAndDeletedFalseOrderByVersionNoDesc(
				NoticeContext.REVISIT, NoticeStatus.PUBLISHED)).thenReturn(Optional.of(notice));
		when(translations.findByNoticeVersionIdAndLanguageCodeAndDeletedFalse(ID, "hi"))
				.thenReturn(Optional.of(ConsentFixtures.translation("hi", null)));

		assertThat(service.activeNotice(NoticeContext.REVISIT, "hi", null, null).grievance())
				.isEqualTo(new GrievanceContact(null, null, "g@example.org", null, null));
	}

	@Test
	@DisplayName("018: a project with its own notice lists only its languages; others list the central ones")
	void languagesOfTheApplicableNoticeOnly() {
		projectNotice();
		when(translations.findByNoticeVersionIdAndDeletedFalseOrderByLanguageCodeAsc(ID)).thenReturn(
				List.of(ConsentFixtures.translation("en", null), ConsentFixtures.translation("kn", null)));
		when(translations.findByNoticeVersionIdAndDeletedFalseOrderByLanguageCodeAsc(PROJECT_NOTICE_ID)).thenReturn(
				List.of(projectTranslation("en", "p.mp3"), projectTranslation("hi", null)));

		assertThat(service.languages(NoticeContext.REGISTRATION, 3)).containsExactly(
				new NoticeLanguage("en", "project-en", true, "English", "LTR"),
				new NoticeLanguage("hi", "project-hi", false, "हिन्दी", "LTR"));
		assertThat(service.languages(NoticeContext.REGISTRATION, 5)).extracting("languageCode")
				.containsExactly("en", "kn");
	}

	@Test
	@DisplayName("018: only the project's configured languages are listed; none given = every published language")
	void languagesFilteredByTheConfiguredOnes() {
		projectNotice();
		when(translations.findByNoticeVersionIdAndDeletedFalseOrderByLanguageCodeAsc(PROJECT_NOTICE_ID)).thenReturn(
				List.of(projectTranslation("as", null), projectTranslation("en", null), projectTranslation("hi", null)));

		assertThat(service.languages(NoticeContext.REGISTRATION, 3, List.of("en", "hi", "bn")))
				.extracting("languageCode").containsExactly("en", "hi");
		assertThat(service.languages(NoticeContext.REGISTRATION, 3, List.of())).extracting("languageCode")
				.containsExactly("as", "en", "hi");
		assertThat(service.languages(NoticeContext.REGISTRATION, 3, null)).extracting("languageCode")
				.containsExactly("as", "en", "hi");
	}

	@Test
	@DisplayName("US1: a project with a notice but no central notice still lists its languages")
	void projectLanguagesWithoutCentralNotice() {
		Notice project = projectNotice();
		project.setContext(NoticeContext.REVISIT);
		when(notices.findFirstByContextAndProjectIdAndStatusAndDeletedFalseOrderByVersionNoDesc(
				NoticeContext.REVISIT, 3, NoticeStatus.PUBLISHED)).thenReturn(Optional.of(project));
		when(translations.findByNoticeVersionIdAndDeletedFalseOrderByLanguageCodeAsc(PROJECT_NOTICE_ID))
				.thenReturn(List.of(projectTranslation("hi", null)));

		assertThat(service.languages(NoticeContext.REVISIT, 3)).extracting("languageCode").containsExactly("hi");
	}

	@Test
	@DisplayName("013, API 22: every active purpose once (latest version), mandatory first, then in the order added")
	void purposeMasterListsEveryActivePurpose() {
		Purpose tele = ConsentFixtures.purpose("P-TELE", false, 365, 1);
		tele.setPurposeId(7L);
		Purpose remOld = ConsentFixtures.purpose("P-REM", false, 365, 1);
		remOld.setPurposeId(3L);
		Purpose remNew = ConsentFixtures.purpose("P-REM", false, 180, 2);
		remNew.setPurposeId(8L);
		Purpose trt = ConsentFixtures.purpose("P-TRT", true, null, 1);
		trt.setPurposeId(2L);
		Purpose reg = ConsentFixtures.purpose("P-REG", true, null, 1);
		reg.setPurposeId(1L);
		when(purposes.findByActiveTrueAndDeletedFalse()).thenReturn(List.of(tele, remNew, trt, remOld, reg));

		List<NoticePurposeView> master = service.purposes();

		assertThat(master).extracting(NoticePurposeView::purposeCode)
				.containsExactly("P-REG", "P-TRT", "P-TELE", "P-REM");
		assertThat(master.get(2)).isEqualTo(new NoticePurposeView("P-TELE", "name P-TELE", "desc P-TELE", false, true,
				365));
		assertThat(master.get(3).validityDays()).isEqualTo(180);
	}
}
