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
import jakarta.validation.constraints.NotBlank;

/**
 * Settings {@code consent.rights.*} (feature 021): when a review or erasure decision is due, how often central opens
 * the reviews of uploaded van withdrawals, and how long a consent check answer is cached.
 *
 * @param dueDays            days to decide a request (the DPDP Rules allow at most 90 for a grievance)
 * @param sweepCron          Quartz cron of the van withdrawal sweep (central)
 * @param sweepLookbackDays  withdrawals captured this many days back are swept
 * @param checkCacheSeconds  Redis cache of a patient's current decisions for {@code POST /consent/v1/check}
 */
@Validated
@ConfigurationProperties(prefix = "consent.rights")
public record RightsProperties(@DefaultValue("30") @Min(1) @Max(90) int dueDays,
		@DefaultValue("0 */15 * * * ?") @NotBlank String sweepCron,
		@DefaultValue("90") @Min(1) @Max(3650) int sweepLookbackDays,
		@DefaultValue("300") @Min(0) @Max(3600) int checkCacheSeconds) {

	/** The defaults above. */
	public static final RightsProperties DEFAULTS = new RightsProperties(30, "0 */15 * * * ?", 90, 300);
}
