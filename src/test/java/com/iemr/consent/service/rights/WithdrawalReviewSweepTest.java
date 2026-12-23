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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;

import com.iemr.consent.config.RightsProperties;
import com.iemr.consent.config.SyncProperties;
import com.iemr.consent.data.consent.Consent;
import com.iemr.consent.data.consent.ConsentPurpose;
import com.iemr.consent.repository.consent.ConsentPurposeRepository;
import com.iemr.consent.repository.consent.ConsentRepository;
import com.iemr.consent.service.sync.SyncOrigin;
import com.iemr.consent.support.TestFixtures;

/** Central opens the reviews of uploaded van withdrawals; one failure does not stop the rest. */
class WithdrawalReviewSweepTest {

	private ConsentRepository consents;

	private ConsentPurposeRepository purposes;

	private RightsRequestWriter writer;

	private WithdrawalReviewSweep sweep;

	@BeforeEach
	void setUp() {
		consents = mock(ConsentRepository.class);
		purposes = mock(ConsentPurposeRepository.class);
		writer = mock(RightsRequestWriter.class);
		PlatformTransactionManager transactions = mock(PlatformTransactionManager.class);
		when(transactions.getTransaction(any())).thenReturn(mock(TransactionStatus.class));
		sweep = new WithdrawalReviewSweep(consents, purposes, writer, transactions, RightsProperties.DEFAULTS,
				TestFixtures.CLOCK);
	}

	@AfterEach
	void central() {
		SyncOrigin.use(null);
	}

	private static Consent withdrawal(String id) {
		Consent consent = new Consent();
		consent.setConsentId(id);
		return consent;
	}

	@Test
	void opensEachMissingReview() {
		Consent first = withdrawal("a");
		Consent second = withdrawal("b");
		ConsentPurpose rem = new ConsentPurpose();
		rem.setPurposeCode("P-REM");
		when(consents.findWithdrawalsWithoutReview(TestFixtures.NOW.minus(Duration.ofDays(90))))
				.thenReturn(List.of(first, second));
		when(purposes.findByConsentIdOrderByConsentPurposeIdAsc("a")).thenReturn(List.of(rem));
		doThrow(new IllegalStateException("boom")).when(writer).openWithdrawalReview(eq(second), any(), isNull());

		assertThat(sweep.openMissingReviews()).isEqualTo(1);
		verify(writer).openWithdrawalReview(first, List.of("P-REM"), null);
	}

	@Test
	void aVanDoesNothing() {
		SyncOrigin.use(new SyncProperties(5, 6, "KA-01", "", 200, 30000));
		assertThat(sweep.openMissingReviews()).isZero();
		verifyNoInteractions(consents);
	}
}
