/*
<<<<<<< Updated upstream
 * AMRIT – Accessible Medical Records via Integrated Technology
=======
 * AMRIT – Accessible Medical Records via Integrated Technologies
>>>>>>> Stashed changes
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

package com.iemr.consent.service.access;

import java.util.List;

import com.iemr.consent.model.access.AccessLogEvent;
import com.iemr.consent.model.access.AccessLogResult;
import com.iemr.consent.utils.auth.AuthenticatedUser;

<<<<<<< Updated upstream
/** Stores data-access log entries (feature 022): who viewed, edited or printed which patient record, and when. */
=======
/** Stores data-access log entries: who viewed, edited or printed which patient record, and when. */
>>>>>>> Stashed changes
public interface DataAccessLogService {

	/**
	 * Stores each entry on its own, in the order given; one result per entry, in the same order. An entry the user
	 * already sent with the same {@code clientEventId} is not stored again.
	 *
	 * @param serviceLine where the accesses happened (FLW for the mobile upload)
	 */
	List<AccessLogResult> record(List<AccessLogEvent> events, String serviceLine, AuthenticatedUser user,
			String sourceIp);
}
