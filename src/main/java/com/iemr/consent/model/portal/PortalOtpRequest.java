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

package com.iemr.consent.model.portal;

import com.iemr.consent.model.consent.ConsentPatterns;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Ask for an OTP to open a consent (portal API P1, feature 020). Never logged.
 *
 * @param phone the 10-digit mobile number the consent SMS was sent to
 */
public record PortalOtpRequest(@NotNull @Pattern(regexp = ConsentPatterns.PHONE) String phone) {

	@Override
	public String toString() {
		return "PortalOtpRequest[phone=******]";
	}
}
