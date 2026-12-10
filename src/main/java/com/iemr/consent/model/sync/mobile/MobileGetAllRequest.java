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

package com.iemr.consent.model.sync.mobile;

import java.sql.Timestamp;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * The FLW mobile downsync request (feature 012, API 21): the fields of FLW-API's {@code GetBenRequestHandler} that
 * consent needs, read the same way (dates as epoch milliseconds or ISO-8601). Other fields the app sends with every
 * {@code getAll} ({@code villageID}, {@code pageNo}, ...) are ignored.
 *
 * @param ashaId   optional; when sent it must be the logged-in user
 * @param fromDate start of the window (inclusive), on when the server received the events ({@code server_received_at})
 * @param toDate   end of the window (inclusive)
 * @param projectId optional project, for the pending actions (as API 15); otherwise the project of each patient's
 *                  latest consent, else central
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record MobileGetAllRequest(Integer ashaId, @NotNull Timestamp fromDate, @NotNull Timestamp toDate,
		@Positive Integer projectId) {

	@JsonIgnore
	@AssertTrue(message = "fromDate must not be after toDate")
	public boolean isWindowValid() {
		return fromDate == null || toDate == null || !fromDate.after(toDate);
	}
}
