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

package com.iemr.consent.service.portal;

/**
 * A portal OTP request kept in Redis (feature 020). {@code phoneEnc} is {@code null} when the phone entered was not
 * the one the consent SMS went to: no OTP was sent and every code is refused, so the answer never tells whether the
 * phone matched.
 *
 * @param challengeId random id given to the page
 * @param consentId   the consent the OTP opens
 * @param phoneEnc    the phone, encrypted; {@code null} when it did not match
 * @param attempts    wrong codes so far
 */
public record PortalChallenge(String challengeId, String consentId, String phoneEnc, int attempts) {

	public PortalChallenge failedAttempt() {
		return new PortalChallenge(challengeId, consentId, phoneEnc, attempts + 1);
	}

	@Override
	public String toString() {
		return "PortalChallenge[challengeId=" + challengeId + "]";
	}
}
