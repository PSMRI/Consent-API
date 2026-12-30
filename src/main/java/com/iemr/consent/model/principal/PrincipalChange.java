/*
 * AMRIT – Accessible Medical Records via Integrated Technologies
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

package com.iemr.consent.model.principal;

import java.time.Instant;
import java.util.Map;

/** What preference and withdrawal requests share: the versions last seen and where the change was made. */
public interface PrincipalChange {

	/** @return version last seen per purpose code */
	Map<String, Integer> versions();

	String deviceId();

	Integer facilityId();

	Integer providerServiceMapId();

	String serviceLine();

	/** @return the device capture time (FLW mobile sync, feature 012); {@code null} means now */
	Instant capturedAt();

	/** @return the withdrawal reason code; only a withdrawal has one */
	default String reason() {
		return null;
	}

	/** @return the withdrawal remarks, plain; only a withdrawal has them */
	default String remarks() {
		return null;
	}
}
