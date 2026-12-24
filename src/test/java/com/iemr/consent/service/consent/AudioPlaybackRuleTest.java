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

package com.iemr.consent.service.consent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.iemr.consent.data.evidence.AudioType;
import com.iemr.consent.data.notice.NoticeTranslation;
import com.iemr.consent.model.consent.AudioPlayback;
import com.iemr.consent.model.consent.SaveConsentRequest;
import com.iemr.consent.support.ConsentFixtures;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;
import com.iemr.consent.utils.response.FieldErrorDetail;

/** Feature 019, FR-003: the audio playbacks sent with a consent. */
class AudioPlaybackRuleTest {

	private final AudioPlaybackRule rule = new AudioPlaybackRule();

	private static NoticeTranslation recorded() {
		NoticeTranslation t = ConsentFixtures.translation("hi", "17/hi-message.mp3");
		t.setAudioSha256("a".repeat(64));
		t.setDeclarationAudioRef("17/hi-declaration.mp3");
		t.setDeclarationAudioSha256("d".repeat(64));
		t.setRepresentativeDeclarationAudioRef("17/hi-guardian.mp3");
		t.setRepresentativeDeclarationAudioSha256("g".repeat(64));
		return t;
	}

	private static SaveConsentRequest request(List<AudioPlayback> playbacks) {
		return new ConsentFixtures.RequestBuilder().playbacks(playbacks).build();
	}

	private static AudioPlayback play(AudioType type, Instant start, Instant end) {
		return new AudioPlayback(type, start, end, new BigDecimal("42.50"), true);
	}

	@Test
	@DisplayName("no playbacks: nothing to check")
	void none() {
		assertThat(rule.check(request(null), recorded())).isEmpty();
		assertThat(rule.check(request(List.of()), recorded())).isEmpty();
	}

	@Test
	@DisplayName("each recording type carries its SHA-256 from the notice translation, in the order sent")
	void checkedWithTheRecordingHash() {
		SaveConsentRequest request = request(null);
		Instant at = request.capturedAt();
		List<AudioPlayback> sent = List.of(play(AudioType.MESSAGE, at.minusSeconds(120), at.minusSeconds(60)),
				play(AudioType.DECLARATION, at.minusSeconds(50), at.minusSeconds(40)),
				play(AudioType.GUARDIAN, at.minusSeconds(30), at.plusSeconds(299)),
				play(AudioType.MESSAGE, at.minus(AudioPlaybackRule.BEFORE_CAPTURE), at));

		List<CheckedPlayback> checked = rule.check(request(sent), recorded());

		assertThat(checked).extracting(CheckedPlayback::playback).containsExactlyElementsOf(sent);
		assertThat(checked).extracting(CheckedPlayback::recordingSha256).containsExactly("a".repeat(64),
				"d".repeat(64), "g".repeat(64), "a".repeat(64));
	}

	@Test
	@DisplayName("a missing recording and a playback outside the window are all reported together")
	void problemsReportedTogether() {
		SaveConsentRequest base = request(null);
		Instant at = base.capturedAt();
		NoticeTranslation messageOnly = ConsentFixtures.translation("hi", "17/hi-message.mp3");
		List<AudioPlayback> sent = List.of(play(AudioType.MESSAGE, at.minusSeconds(60), at),
				play(AudioType.DECLARATION, at.minusSeconds(60), at),
				play(AudioType.GUARDIAN, at.minusSeconds(60), at),
				play(AudioType.MESSAGE, at.minus(AudioPlaybackRule.BEFORE_CAPTURE).minusSeconds(1), at),
				play(AudioType.MESSAGE, at, at.plus(AudioPlaybackRule.AFTER_CAPTURE).plusSeconds(1)));

		assertThatThrownBy(() -> rule.check(request(sent), messageOnly))
				.isInstanceOfSatisfying(ConsentApiException.class, e -> {
					assertThat(e.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED);
					assertThat(e.getDetails()).extracting(FieldErrorDetail::field).containsExactly(
							"audioPlaybacks[1].audioType", "audioPlaybacks[2].audioType", "audioPlaybacks[3]",
							"audioPlaybacks[4]");
				});
	}

	@Test
	@DisplayName("a recording stored without a hash is still accepted, with no hash")
	void recordingWithoutHash() {
		SaveConsentRequest base = request(null);
		Instant at = base.capturedAt();
		NoticeTranslation t = ConsentFixtures.translation("hi", "17/hi-message.mp3");

		assertThat(rule.check(request(List.of(play(AudioType.MESSAGE, at, at))), t))
				.extracting(CheckedPlayback::recordingSha256).containsExactly((String) null);
	}

	@Test
	@DisplayName("endedAt before startedAt fails the request check")
	void order() {
		Instant at = Instant.parse("2026-12-22T10:00:00Z");
		assertThat(play(AudioType.MESSAGE, at, at.plusSeconds(1)).isInOrder()).isTrue();
		assertThat(play(AudioType.MESSAGE, at, at).isInOrder()).isTrue();
		assertThat(play(AudioType.MESSAGE, at, at.minusSeconds(1)).isInOrder()).isFalse();
		assertThat(play(AudioType.MESSAGE, null, at).isInOrder()).isTrue();
		assertThat(play(AudioType.MESSAGE, at, null).isInOrder()).isTrue();
	}
}
