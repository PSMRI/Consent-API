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

package com.iemr.consent.model.portal;

/**
 * A verified beneficiary's view token (portal API P2, feature 020): send it as {@code X-Consent-View-Token} to read
 * the consent (API P3). Opens only that consent. Never logged.
 *
 * @param viewToken        random, URL-safe
 * @param expiresInSeconds how long it is valid
 */
public record PortalTokenView(String viewToken, long expiresInSeconds) {

	@Override
	public String toString() {
		return "PortalTokenView[viewToken=******]";
	}
}
