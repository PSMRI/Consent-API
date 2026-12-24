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

import java.time.Clock;
import java.util.List;

import org.springframework.stereotype.Component;

import com.iemr.consent.data.consent.Consent;
import com.iemr.consent.data.evidence.ConsentEvidence;
import com.iemr.consent.data.evidence.EvidenceType;
import com.iemr.consent.model.consent.AudioPlayback;
import com.iemr.consent.repository.evidence.ConsentEvidenceRepository;
import com.iemr.consent.utils.auth.AuthenticatedUser;

/**
 * Writes one {@code AUDIO_PLAYBACK} proof row per checked playback (feature 019, FR-004), in the consent's
 * transaction: which recording, when it started and ended, the seconds played ({@code DurationSec}), whether it
 * played to the end, and the recording's SHA-256.
 */
@Component
public class AudioPlaybackProofWriter {

	private final ConsentEvidenceRepository repository;

	private final Clock clock;

	public AudioPlaybackProofWriter(ConsentEvidenceRepository repository, Clock clock) {
		this.repository = repository;
		this.clock = clock;
	}

	/** Writes nothing when no playback was sent. */
	public void write(Consent consent, List<CheckedPlayback> playbacks, AuthenticatedUser user) {
		if (playbacks.isEmpty()) {
			return;
		}
		repository.saveAll(playbacks.stream().map(checked -> {
			AudioPlayback p = checked.playback();
			ConsentEvidence row = ProofRows.row(consent, EvidenceType.AUDIO_PLAYBACK, user, clock);
			row.setAudioType(p.audioType());
			row.setPlaybackStartedAt(p.startedAt());
			row.setPlaybackEndedAt(p.endedAt());
			row.setPlayedToEnd(p.playedToEnd());
			row.setDurationSec(p.playedSeconds());
			row.setSha256(checked.recordingSha256());
			return row;
		}).toList());
	}
}
