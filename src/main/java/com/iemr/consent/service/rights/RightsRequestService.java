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

package com.iemr.consent.service.rights;

import java.util.List;

import com.iemr.consent.data.rights.RightsRequestType;
import com.iemr.consent.data.rights.RightsStatus;
import com.iemr.consent.model.rights.ErasureRequest;
import com.iemr.consent.model.rights.RightsCompletionRequest;
import com.iemr.consent.model.rights.RightsDecisionRequest;
import com.iemr.consent.model.rights.RightsRequestDetail;
import com.iemr.consent.model.rights.RightsRequestPage;
import com.iemr.consent.model.rights.RightsRequestView;
import com.iemr.consent.utils.auth.AuthenticatedUser;

/**
 * Rights requests: erasure requests from staff and the portal, the patient's list, and the review queue
 * of the admin / grievance officer. The decision is recorded; the deletion is done by the data owners.
 */
public interface RightsRequestService {

	/** Staff raise an erasure request; a repeat of the same key returns the same request. */
	RightsRequestView raiseErasure(ErasureRequest request, String requestKey, AuthenticatedUser user, String sourceIp);

	/** The beneficiary asks in the portal for erasure of their data, from the consent in the SMS. */
	RightsRequestView raiseFromPortal(String consentId, String remarks, String requestKey, String sourceIp);

	/** The patient's requests, newest first; {@code erasureOnly} hides withdrawal reviews. */
	List<RightsRequestView> forPatient(Long benRegId, boolean erasureOnly);

	/** The queue, oldest due first. */
	RightsRequestPage search(RightsStatus status, RightsRequestType type, int page, int size);

	/** One request in full (name, remarks, notes); audited. */
	RightsRequestDetail detail(String referenceNo, AuthenticatedUser user, String sourceIp);

	/** KEEP closes it; ANONYMISE or DELETE leave it ACTION_PENDING. The same decision again changes nothing. */
	RightsRequestDetail decide(String referenceNo, RightsDecisionRequest request, AuthenticatedUser user,
			String sourceIp);

	/** The anonymisation or deletion was done; closes the request. Repeating it changes nothing. */
	RightsRequestDetail complete(String referenceNo, RightsCompletionRequest request, AuthenticatedUser user,
			String sourceIp);
}
