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

package com.iemr.consent.service.portal;

import com.iemr.consent.model.portal.PortalChallengeView;
import com.iemr.consent.model.portal.PortalErasureRequest;
import com.iemr.consent.model.portal.PortalTokenView;
import com.iemr.consent.model.portal.PortalWithdrawalRequest;
import com.iemr.consent.model.portal.PublicConsentView;
import com.iemr.consent.model.rights.RightsRequestView;

/**
 * The beneficiary portal (feature 020): the beneficiary opens the consent link from the SMS, proves the phone the SMS
 * went to with an OTP, and reads that consent. No staff login.
 */
public interface PortalService {

	/** P1: sends an OTP if {@code phone} is the phone the consent SMS went to; the same answer either way. */
	PortalChallengeView requestOtp(String consentId, String phone, String clientIp);

	/** P2: checks the code and returns a view token for that consent. */
	PortalTokenView verify(String consentId, String challengeId, String otp, String clientIp);

	/** P3: the consent, for a valid view token of that consent. */
	PublicConsentView view(String consentId, String viewToken, String clientIp);

	/**
	 * P4: the beneficiary withdraws purposes of that consent (recorded like API 11, nothing deleted) and gets the
	 * consent back with each purpose's state today.
	 */
	PublicConsentView withdraw(String consentId, String viewToken, PortalWithdrawalRequest body, String requestKey,
			String clientIp);

	/** P5: the beneficiary asks for their data to be erased; returns the reference number to quote. */
	RightsRequestView requestErasure(String consentId, String viewToken, PortalErasureRequest body, String requestKey,
			String clientIp);
}
