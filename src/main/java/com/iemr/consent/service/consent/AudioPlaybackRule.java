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

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import com.iemr.consent.data.evidence.AudioType;
import com.iemr.consent.data.notice.NoticeTranslation;
import com.iemr.consent.model.consent.AudioPlayback;
import com.iemr.consent.model.consent.SaveConsentRequest;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;
import com.iemr.consent.utils.response.FieldErrorDetail;

/**
 * Checks the audio playbacks sent with a consent (feature 019, FR-003): each was played no earlier than 24 hours
 * before {@code capturedAt} and ended no later than 5 minutes after it (both are device time), and the notice
 * translation shown has a recording of that type. Every problem is reported together. Each playback that passes
 * carries the SHA-256 of the recording, taken from the notice translation, never from the app.
 */
@Component
public class AudioPlaybackRule {

	static final Duration BEFORE_CAPTURE = Duration.ofHours(24);

	static final Duration AFTER_CAPTURE = Duration.ofMinutes(5);

	/** The checked playbacks, in the order sent; empty when none were sent. */
	public List<CheckedPlayback> check(SaveConsentRequest request, NoticeTranslation shown) {
		List<AudioPlayback> playbacks = request.audioPlaybacks();
		if (playbacks == null || playbacks.isEmpty()) {
			return List.of();
		}
		Instant earliest = request.capturedAt().minus(BEFORE_CAPTURE);
		Instant latest = request.capturedAt().plus(AFTER_CAPTURE);
		List<FieldErrorDetail> errors = new ArrayList<>();
		List<CheckedPlayback> checked = new ArrayList<>();
		for (int i = 0; i < playbacks.size(); i++) {
			AudioPlayback playback = playbacks.get(i);
			String field = "audioPlaybacks[" + i + "]";
			if (playback.startedAt().isBefore(earliest) || playback.endedAt().isAfter(latest)) {
				errors.add(new FieldErrorDetail(field,
						"must be between 24 hours before and 5 minutes after capturedAt"));
			}
			if (recording(shown, playback.audioType()) == null) {
				errors.add(new FieldErrorDetail(field + ".audioType",
						"has no recording in the notice language shown"));
			} else {
				checked.add(new CheckedPlayback(playback, sha256(shown, playback.audioType())));
			}
		}
		if (!errors.isEmpty()) {
			throw new ConsentApiException(ErrorCode.VALIDATION_FAILED, null, null, errors);
		}
		return checked;
	}

	private static String recording(NoticeTranslation t, AudioType type) {
		return switch (type) {
			case MESSAGE -> t.getAudioRef();
			case DECLARATION -> t.getDeclarationAudioRef();
			case GUARDIAN -> t.getRepresentativeDeclarationAudioRef();
		};
	}

	private static String sha256(NoticeTranslation t, AudioType type) {
		return switch (type) {
			case MESSAGE -> t.getAudioSha256();
			case DECLARATION -> t.getDeclarationAudioSha256();
			case GUARDIAN -> t.getRepresentativeDeclarationAudioSha256();
		};
	}
}
