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

package com.iemr.consent.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * Settings of the beneficiary portal ({@code consent.portal.*}, feature 020).
 *
 * @param challengeMinutes       how long an OTP challenge can be verified
 * @param viewTokenMinutes       how long a verified beneficiary can read the consent
 * @param maxAttempts            wrong codes allowed per challenge
 * @param sendsPerConsentPerHour OTP requests per consent ID per hour
 * @param sendsPerIpPerHour      OTP requests per client IP per hour
 * @param verifiesPerIpPerHour   OTP checks per client IP per hour
 */
@Validated
@ConfigurationProperties(prefix = "consent.portal")
public record PortalProperties(@DefaultValue("10") @Min(1) @Max(30) int challengeMinutes,
		@DefaultValue("15") @Min(1) @Max(60) int viewTokenMinutes,
		@DefaultValue("5") @Min(1) @Max(10) int maxAttempts,
		@DefaultValue("3") @Min(1) int sendsPerConsentPerHour,
		@DefaultValue("20") @Min(1) int sendsPerIpPerHour,
		@DefaultValue("30") @Min(1) int verifiesPerIpPerHour) {

	/** The defaults above. */
	public static final PortalProperties DEFAULTS = new PortalProperties(10, 15, 5, 3, 20, 30);
}
