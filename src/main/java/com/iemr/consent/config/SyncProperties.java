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

package com.iemr.consent.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Positive;

/**
 * Offline sync settings (feature 011). Set only on a van (or another offline server): the existing AMRIT data sync
 * uploads rows that carry a {@code VanID}, so every cm_ row this server writes is stamped with these values. Central
 * leaves {@code vanId} unset.
 *
 * @param vanId          this van's {@code m_van} ID; unset = central
 * @param parkingPlaceId this van's parking place ID
 * @param vehicleNo      this van's vehicle number (optional)
 * @param centralBaseUrl central Consent-API base URL, e.g. {@code https://central/consentapi}; evidence files are
 *                       pushed there
 * @param pushBatchSize  most evidence files pushed in one sync run
 * @param timeoutMs      connect and read timeout of one push to central
 */
@Validated
@ConfigurationProperties(prefix = "consent.sync")
public record SyncProperties(@Positive Integer vanId, @Positive Integer parkingPlaceId, String vehicleNo,
		@DefaultValue("") String centralBaseUrl, @DefaultValue("200") @Positive int pushBatchSize,
		@DefaultValue("30000") @Positive int timeoutMs) {

	/** Central: no van values, nothing to push to. */
	public static final SyncProperties CENTRAL = new SyncProperties(null, null, null, "", 200, 30000);

	/** @return whether this server is a van (its rows are uploaded by the van sync) */
	public boolean isVan() {
		return vanId != null;
	}

	/** @return whether evidence files can be pushed: a van with a central URL */
	public boolean canPush() {
		return isVan() && centralBaseUrl != null && !centralBaseUrl.isBlank();
	}
}
