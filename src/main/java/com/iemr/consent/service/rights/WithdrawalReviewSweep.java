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

package com.iemr.consent.service.rights;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.iemr.consent.config.RightsProperties;
import com.iemr.consent.data.consent.Consent;
import com.iemr.consent.data.consent.ConsentPurpose;
import com.iemr.consent.repository.consent.ConsentPurposeRepository;
import com.iemr.consent.repository.consent.ConsentRepository;
import com.iemr.consent.service.sync.SyncOrigin;

/**
 * Opens the review of withdrawals that have none (feature 021): van withdrawals uploaded to central by the MMU-API
 * sync, which never pass through central's {@code WithdrawalWriter}. Central only; each review in its own transaction,
 * so one failure does not stop the rest.
 */
@Service
public class WithdrawalReviewSweep {

	private static final Logger LOGGER = LoggerFactory.getLogger(WithdrawalReviewSweep.class);

	private final ConsentRepository consents;

	private final ConsentPurposeRepository purposes;

	private final RightsRequestWriter writer;

	private final TransactionTemplate transactions;

	private final RightsProperties settings;

	private final Clock clock;

	public WithdrawalReviewSweep(ConsentRepository consents, ConsentPurposeRepository purposes,
			RightsRequestWriter writer, PlatformTransactionManager transactionManager, RightsProperties settings,
			Clock clock) {
		this.consents = consents;
		this.purposes = purposes;
		this.writer = writer;
		this.transactions = new TransactionTemplate(transactionManager);
		this.settings = settings;
		this.clock = clock;
	}

	/** @return how many reviews were opened */
	public int openMissingReviews() {
		if (SyncOrigin.current().isVan()) {
			return 0;
		}
		List<Consent> withdrawals = consents
				.findWithdrawalsWithoutReview(clock.instant().minus(Duration.ofDays(settings.sweepLookbackDays())));
		int opened = 0;
		for (Consent withdrawal : withdrawals) {
			try {
				transactions.executeWithoutResult(status -> writer.openWithdrawalReview(withdrawal,
						purposes.findByConsentIdOrderByConsentPurposeIdAsc(withdrawal.getConsentId()).stream()
								.map(ConsentPurpose::getPurposeCode).toList(),
						null));
				opened++;
			} catch (RuntimeException e) {
				LOGGER.warn("Review of a withdrawal could not be opened ({})", e.getClass().getSimpleName());
			}
		}
		return opened;
	}
}
