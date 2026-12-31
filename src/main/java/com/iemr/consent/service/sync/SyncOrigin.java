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

package com.iemr.consent.service.sync;

import org.springframework.stereotype.Component;

import com.iemr.consent.config.SyncProperties;

/**
 * Where this server sits in the offline sync (feature 011): central, or a van with its van values. Published to a
 * static holder because JPA creates entity listeners itself ({@code AuditColumnsListener}) and consent ids are drawn
 * by a static helper ({@code ConsentIds}). Until the application has started, the origin is central.
 */
@Component
public class SyncOrigin {

	private static volatile SyncProperties current = SyncProperties.CENTRAL;

	public SyncOrigin(SyncProperties properties) {
		use(properties);
	}

	/** @return the origin of this server */
	public static SyncProperties current() {
		return current;
	}

	/** Sets the origin; {@code null} means central. */
	public static void use(SyncProperties properties) {
		current = properties == null ? SyncProperties.CENTRAL : properties;
	}
}
