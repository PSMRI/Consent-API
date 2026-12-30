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

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.iemr.consent.config.SyncProperties;

/** Central versus van origin (feature 011). */
class SyncOriginTest {

	@AfterEach
	void central() {
		SyncOrigin.use(null);
	}

	@Test
	void theBeanPublishesItsSettings() {
		SyncProperties van = new SyncProperties(5, 2, null, "https://central/consentapi", 50, 1000);

		new SyncOrigin(van);

		assertThat(SyncOrigin.current()).isSameAs(van);
		assertThat(van.isVan()).isTrue();
		assertThat(van.canPush()).isTrue();
	}

	@Test
	void nullMeansCentral() {
		SyncOrigin.use(null);

		assertThat(SyncOrigin.current()).isSameAs(SyncProperties.CENTRAL);
		assertThat(SyncProperties.CENTRAL.isVan()).isFalse();
		assertThat(SyncProperties.CENTRAL.canPush()).isFalse();
	}

	@Test
	void aVanWithoutCentralUrlCannotPush() {
		assertThat(new SyncProperties(5, null, null, " ", 50, 1000).canPush()).isFalse();
		assertThat(new SyncProperties(5, null, null, null, 50, 1000).canPush()).isFalse();
	}
}
