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

package com.iemr.consent.service.principal;

import com.iemr.consent.model.principal.PatientConsents;
import com.iemr.consent.model.principal.PreferenceRequest;
import com.iemr.consent.model.principal.WithdrawalRequest;
import com.iemr.consent.model.principal.WithdrawalResult;
import com.iemr.consent.utils.auth.AuthenticatedUser;

/** A patient's consents in the preference centre. */
public interface PrincipalConsentService {

	/** Current decisions and full history; both empty for a patient with no consent. */
	PatientConsents consents(Long benRegId);

	/**
	 * Changes purposes to GRANT or DENY. A repeat with the same request key changes nothing and returns the current consents.
	 *
	 * @param requestHash hash of the patient id and the body, so a key cannot replay another patient
	 */
	PatientConsents changePreference(Long benRegId, PreferenceRequest request, String requestKey,
			String requestHash, AuthenticatedUser user, String sourceIp);

	/** Withdraws purposes or {@code ALL}; repeats behave as for {@link #changePreference}. */
	WithdrawalResult withdraw(Long benRegId, WithdrawalRequest request, String requestKey, String requestHash,
			AuthenticatedUser user, String sourceIp);
}
