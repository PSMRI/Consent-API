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

package com.iemr.consent.data;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.iemr.consent.config.SyncProperties;
import com.iemr.consent.data.consent.ConsentPurpose;
import com.iemr.consent.service.sync.SyncOrigin;

/** Van stamping and upload re-queueing of the common columns (feature 011). */
class AuditColumnsListenerTest {

	private final AuditColumnsListener listener = new AuditColumnsListener();

	@AfterEach
	void central() {
		SyncOrigin.use(null);
	}

	@Test
	void vanRowsCarryTheVanColumns() {
		SyncOrigin.use(new SyncProperties(12, 4, "KA01AB1234", "https://central", 200, 30000));
		ConsentPurpose row = new ConsentPurpose();

		listener.stampOrigin(row);

		assertThat(row.getVanId()).isEqualTo(12);
		assertThat(row.getParkingPlaceId()).isEqualTo(4);
		assertThat(row.getVehicalNo()).isEqualTo("KA01AB1234");
	}

	@Test
	void centralRowsHaveNoVan() {
		ConsentPurpose row = new ConsentPurpose();

		listener.stampOrigin(row);

		assertThat(row.getVanId()).isNull();
		assertThat(row.getParkingPlaceId()).isNull();
		assertThat(row.getVehicalNo()).isNull();
	}

	@Test
	void changedRowsAreUploadedAgain() {
		ConsentPurpose row = new ConsentPurpose();
		row.setProcessed("P");

		listener.markForUpload(row);

		assertThat(row.getProcessed()).isEqualTo(AuditColumnsListener.NOT_SYNCED).isEqualTo("N");
	}
}
