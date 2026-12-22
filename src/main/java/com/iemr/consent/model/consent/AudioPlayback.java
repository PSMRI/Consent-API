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

package com.iemr.consent.model.consent;

import java.math.BigDecimal;
import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.iemr.consent.data.evidence.AudioType;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

/**
 * One playback of a recording of the notice shown, sent with the consent (feature 019): play pressed until it stopped
 * or ended; a replay is a new entry. Times are device time, like {@code capturedAt}.
 *
 * @param audioType     which recording was played
 * @param startedAt     when play started
 * @param endedAt       when it stopped or ended
 * @param playedSeconds seconds of audio actually played (pauses and skips excluded)
 * @param playedToEnd   {@code true} when the recording played to its end
 */
public record AudioPlayback(@NotNull AudioType audioType, @NotNull Instant startedAt, @NotNull Instant endedAt,
		@NotNull @DecimalMin("0") @DecimalMax("3600") @Digits(integer = 4, fraction = 2)
		BigDecimal playedSeconds,
		@NotNull Boolean playedToEnd) {

	@JsonIgnore
	@AssertTrue(message = "endedAt must not be before startedAt")
	public boolean isInOrder() {
		return startedAt == null || endedAt == null || !endedAt.isBefore(startedAt);
	}
}
