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

package com.iemr.consent.model.access;

import java.time.Instant;
import java.util.List;

import com.iemr.consent.data.access.DataAccessLog;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.response.FieldErrorDetail;

/**
<<<<<<< Updated upstream
 * The answer for one data-access log entry (feature 022). The app may delete the entry from the device when the status
=======
 * The answer for one data-access log entry. The app may delete the entry from the device when the status
>>>>>>> Stashed changes
 * is ACCEPTED or DUPLICATE.
 *
 * @param clientEventId    as sent
 * @param status           accepted, duplicate or rejected
 * @param serverReceivedAt when the server stored the entry (the first time, for a duplicate)
 * @param serverSeq        the server's order of arrival
 * @param errorCode        the refusal's error code, when rejected
 * @param message          a safe message, when rejected
 * @param details          field errors, when rejected for invalid fields
 */
public record AccessLogResult(String clientEventId, AccessLogStatus status, Instant serverReceivedAt, Long serverSeq,
		String errorCode, String message, List<FieldErrorDetail> details) {

	public static AccessLogResult accepted(DataAccessLog row) {
		return stored(AccessLogStatus.ACCEPTED, row);
	}

	public static AccessLogResult duplicate(DataAccessLog row) {
		return stored(AccessLogStatus.DUPLICATE, row);
	}

	public static AccessLogResult rejected(String clientEventId, ConsentApiException e) {
		return new AccessLogResult(clientEventId, AccessLogStatus.REJECTED, null, null, e.getErrorCode().name(),
				e.getMessage(), e.getDetails());
	}

	private static AccessLogResult stored(AccessLogStatus status, DataAccessLog row) {
		return new AccessLogResult(row.getClientEventId(), status, row.getServerReceivedAt(), row.getDataAccessLogId(),
				null, null, null);
	}
}
