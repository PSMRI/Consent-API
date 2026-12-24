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

package com.iemr.consent.jobs;

import org.quartz.DisallowConcurrentExecution;
import org.quartz.JobExecutionContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.quartz.QuartzJobBean;

import com.iemr.consent.service.rights.WithdrawalReviewSweep;

/** Quartz job (feature 021): opens the reviews of uploaded van withdrawals ({@code consent.rights.sweep-cron}). */
@DisallowConcurrentExecution
public class WithdrawalReviewJob extends QuartzJobBean {

	private static final Logger LOGGER = LoggerFactory.getLogger(WithdrawalReviewJob.class);

	private final WithdrawalReviewSweep sweep;

	public WithdrawalReviewJob(WithdrawalReviewSweep sweep) {
		this.sweep = sweep;
	}

	@Override
	protected void executeInternal(JobExecutionContext context) {
		int opened = sweep.openMissingReviews();
		if (opened > 0) {
			LOGGER.info("Opened {} withdrawal review(s)", opened);
		}
	}
}
