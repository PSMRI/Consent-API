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

import com.iemr.consent.model.consent.AudioPlayback;

/**
 * A playback that passed {@link AudioPlaybackRule}, with the SHA-256 of the recording played, taken from the notice
 * translation shown (feature 019).
 *
 * @param playback        as the app sent it
 * @param recordingSha256 SHA-256 of that recording; {@code null} when the recording was stored without one
 */
public record CheckedPlayback(AudioPlayback playback, String recordingSha256) {
}
