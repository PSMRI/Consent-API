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

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.quartz.JobExecutionContext;

import com.iemr.consent.service.rights.WithdrawalReviewSweep;

/** The job runs the van withdrawal sweep. */
class WithdrawalReviewJobTest {

	@Test
	void runsTheSweep() {
		WithdrawalReviewSweep sweep = mock(WithdrawalReviewSweep.class);
		when(sweep.openMissingReviews()).thenReturn(2, 0);
		WithdrawalReviewJob job = new WithdrawalReviewJob(sweep);

		job.executeInternal(mock(JobExecutionContext.class));
		job.executeInternal(mock(JobExecutionContext.class));

		verify(sweep, times(2)).openMissingReviews();
	}
}
