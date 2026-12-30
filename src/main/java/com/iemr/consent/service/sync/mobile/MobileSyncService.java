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

package com.iemr.consent.service.sync.mobile;

import java.util.List;

import com.iemr.consent.model.sync.mobile.MobileGetAllRequest;
import com.iemr.consent.model.sync.mobile.MobilePatientConsents;
import com.iemr.consent.model.sync.mobile.MobileSyncRow;
import com.iemr.consent.model.sync.mobile.MobileSyncRowResult;
import com.iemr.consent.utils.auth.AuthenticatedUser;
import com.iemr.consent.utils.http.ForwardedAuth;

/** FLW mobile consent sync (feature 012): upsync (API 20) and downsync (API 21), shaped like FLW-API's pairs. */
public interface MobileSyncService {

	/**
	 * Saves each row on its own through the APIs 7, 10 and 11 services, in capture-time order.
	 *
	 * @return one result per row, in the order sent
	 */
	List<MobileSyncRowResult> saveAll(List<MobileSyncRow> rows, AuthenticatedUser user, String sourceIp,
			ForwardedAuth auth);

	/**
	 * Every event created in the window, by anyone, for the patients the user has ever recorded consent for, by
	 * patient, with each patient's current decisions and pending actions.
	 *
	 * @throws com.iemr.consent.utils.exception.ConsentApiException {@code ACCESS_DENIED} when {@code ashaId} is
	 *                                                              another user
	 */
	List<MobilePatientConsents> getAll(MobileGetAllRequest request, AuthenticatedUser user);
}
