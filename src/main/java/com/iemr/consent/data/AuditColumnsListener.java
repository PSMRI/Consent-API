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

import com.iemr.consent.config.SyncProperties;
import com.iemr.consent.service.sync.SyncOrigin;

import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;

/**
 * Keeps the common AMRIT sync columns right on every cm_ row (feature 011), as the other AMRIT services do:
 * <ul>
 * <li>a new row on a van carries the van's {@code VanID}, {@code ParkingPlaceID} and {@code VehicalNo}, so the
 * existing van upload picks it up (it uploads rows with a {@code VanID}); central leaves them empty;</li>
 * <li>a changed row gets {@code Processed='N'} again, so the change is uploaded at the next sync instead of being
 * lost behind {@code Processed='P'}.</li>
 * </ul>
 * Bulk JPQL updates do not pass through here; they set {@code processed = 'N'} themselves.
 */
public class AuditColumnsListener {

	/** {@code Processed} of a row that still has to be uploaded. */
	public static final String NOT_SYNCED = "N";

	@PrePersist
	public void stampOrigin(AuditColumns row) {
		SyncProperties origin = SyncOrigin.current();
		if (origin.isVan()) {
			row.setVanId(origin.vanId());
			row.setParkingPlaceId(origin.parkingPlaceId());
			row.setVehicalNo(origin.vehicleNo());
		}
	}

	@PreUpdate
	public void markForUpload(AuditColumns row) {
		row.setProcessed(NOT_SYNCED);
	}
}
