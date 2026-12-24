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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.iemr.consent.data.consent.Consent;
import com.iemr.consent.data.evidence.AudioType;
import com.iemr.consent.data.evidence.ConsentEvidence;
import com.iemr.consent.data.evidence.EvidenceType;
import com.iemr.consent.model.consent.AudioPlayback;
import com.iemr.consent.repository.evidence.ConsentEvidenceRepository;
import com.iemr.consent.support.ConsentFixtures;
import com.iemr.consent.support.TestFixtures;

/** Feature 019, FR-004: each playback is an AUDIO_PLAYBACK proof row of the consent. */
class AudioPlaybackProofWriterTest {

	private final ConsentEvidenceRepository repository = mock(ConsentEvidenceRepository.class);

	private final AudioPlaybackProofWriter writer = new AudioPlaybackProofWriter(repository, TestFixtures.CLOCK);

	@Test
	@DisplayName("one row per playback, with the times, seconds played, end flag and recording hash")
	@SuppressWarnings("unchecked")
	void writesOneRowPerPlayback() {
		Consent consent = new Consent();
		consent.setConsentId("26122212345");
		Instant start = Instant.parse("2026-12-22T09:58:00Z");
		CheckedPlayback message = new CheckedPlayback(new AudioPlayback(AudioType.MESSAGE, start,
				start.plusSeconds(45), new BigDecimal("44.80"), true), "a".repeat(64));
		CheckedPlayback guardian = new CheckedPlayback(new AudioPlayback(AudioType.GUARDIAN, start.plusSeconds(60),
				start.plusSeconds(65), new BigDecimal("5.00"), false), null);

		writer.write(consent, List.of(message, guardian), ConsentFixtures.WORKER);

		ArgumentCaptor<List<ConsentEvidence>> saved = ArgumentCaptor.forClass(List.class);
		verify(repository).saveAll(saved.capture());
		assertThat(saved.getValue()).hasSize(2);
		ConsentEvidence row = saved.getValue().get(0);
		assertThat(row.getConsentId()).isEqualTo("26122212345");
		assertThat(row.getType()).isEqualTo(EvidenceType.AUDIO_PLAYBACK);
		assertThat(row.getType().isFile()).isFalse();
		assertThat(row.getAudioType()).isEqualTo(AudioType.MESSAGE);
		assertThat(row.getPlaybackStartedAt()).isEqualTo(start);
		assertThat(row.getPlaybackEndedAt()).isEqualTo(start.plusSeconds(45));
		assertThat(row.getDurationSec()).isEqualByComparingTo("44.80");
		assertThat(row.getPlayedToEnd()).isTrue();
		assertThat(row.getSha256()).isEqualTo("a".repeat(64));
		assertThat(row.getUploadedBy()).isEqualTo(42L);
		assertThat(row.getCreatedAt()).isEqualTo(TestFixtures.NOW);
		ConsentEvidence second = saved.getValue().get(1);
		assertThat(second.getAudioType()).isEqualTo(AudioType.GUARDIAN);
		assertThat(second.getPlayedToEnd()).isFalse();
		assertThat(second.getSha256()).isNull();
	}

	@Test
	@DisplayName("no playbacks: nothing written")
	void noneWritesNothing() {
		writer.write(new Consent(), List.of(), ConsentFixtures.WORKER);

		verify(repository, never()).saveAll(any());
	}
}
