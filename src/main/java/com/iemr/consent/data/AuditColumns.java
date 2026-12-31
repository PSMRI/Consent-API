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

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;

/**
 * The common AMRIT audit and sync columns every cm_ table carries (features 009 and 011). The van sync owns
 * {@code VanSerialNo}, {@code SyncedBy} and {@code SyncedDate}; {@link AuditColumnsListener} stamps the van columns on
 * insert and sets {@code Processed='N'} on every update, so changed rows are uploaded again.
 */
@Getter
@Setter
@MappedSuperclass
@EntityListeners(AuditColumnsListener.class)
public abstract class AuditColumns {

	public static final String SYSTEM_USER = "consent-system";

	@Column(name = "CreatedBy", nullable = false, updatable = false)
	private String createdBy;

	@Column(name = "CreatedDate", insertable = false, updatable = false)
	private Instant createdDate;

	@Column(name = "ModifiedBy")
	private String modifiedBy;

	@Column(name = "LastModDate", insertable = false, updatable = false)
	private Instant lastModDate;

	@Column(name = "Deleted", nullable = false)
	private boolean deleted;

	@Column(name = "Processed", insertable = false)
	private String processed;

	@Column(name = "VanSerialNo", insertable = false, updatable = false)
	private Long vanSerialNo;

	@Column(name = "VanID", updatable = false)
	private Integer vanId;

	@Column(name = "VehicalNo", updatable = false)
	private String vehicalNo;

	@Column(name = "ParkingPlaceID", updatable = false)
	private Integer parkingPlaceId;

	@Column(name = "SyncedBy", insertable = false, updatable = false)
	private String syncedBy;

	@Column(name = "SyncedDate", insertable = false, updatable = false)
	private Instant syncedDate;
}
