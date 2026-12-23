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

package com.iemr.consent.service.check;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.iemr.consent.data.consent.ConsentPurpose;
import com.iemr.consent.data.consent.PurposeStatus;
import com.iemr.consent.model.check.ConsentCheckRequest;
import com.iemr.consent.model.check.ConsentCheckResult;
import com.iemr.consent.repository.consent.ConsentPurposeRepository;
import com.iemr.consent.service.principal.EffectiveStatus;
import com.iemr.consent.support.TestFixtures;

/** API 25: allowed only when granted and not expired; each refusal carries its reason. */
class ConsentCheckServiceTest {

	private ConsentPurposeRepository purposes;

	private ConsentCheckCache cache;

	private ConsentCheckService service;

	@BeforeEach
	void setUp() {
		purposes = mock(ConsentPurposeRepository.class);
		cache = mock(ConsentCheckCache.class);
		service = new ConsentCheckService(purposes, cache, new EffectiveStatus(TestFixtures.CLOCK));
	}

	private static ConsentPurpose row(String code, PurposeStatus status, Instant validUntil) {
		ConsentPurpose row = new ConsentPurpose();
		row.setPurposeCode(code);
		row.setStatus(status);
		row.setValidUntil(validUntil);
		row.setVersionNo(2);
		return row;
	}

	@Test
	void readsTheDecisionsOnceAndCachesThem() {
		when(cache.get(1001L)).thenReturn(Optional.empty());
		when(purposes.findByBeneficiaryRegIdAndCurrentTrue(1001L)).thenReturn(List.of(
				row("P-REG", PurposeStatus.GRANTED, null),
				row("P-REM", PurposeStatus.WITHDRAWN, null),
				row("P-SHR", PurposeStatus.GRANTED, TestFixtures.NOW.minusSeconds(1)),
				row("P-FAM", PurposeStatus.DENIED, null),
				row("P-TELE", PurposeStatus.RECONSENT_REQUIRED, null)));

		ConsentCheckResult result = service.check(new ConsentCheckRequest(1001L,
				List.of("P-REG", "P-REM", "P-SHR", "P-FAM", "P-TELE", "P-TB")));

		assertThat(result.beneficiaryRegId()).isEqualTo(1001L);
		assertThat(result.results()).extracting(ConsentCheckResult.PurposeCheck::allowed)
				.containsExactly(true, false, false, false, false, false);
		assertThat(result.results()).extracting(ConsentCheckResult.PurposeCheck::reason).containsExactly(null,
				"CONSENT_WITHDRAWN", "CONSENT_EXPIRED", "CONSENT_DENIED", "RECONSENT_REQUIRED", "CONSENT_NOT_FOUND");
		assertThat(result.results().get(0).versionNo()).isEqualTo(2);
		assertThat(result.results().get(5).status()).isNull();
		verify(cache).put(any(), any());
	}

	@Test
	void usesTheCache() {
		when(cache.get(1001L)).thenReturn(Optional.of(List.of(
				new CachedDecision("P-REM", PurposeStatus.GRANTED, null, 1),
				new CachedDecision("P-REM", PurposeStatus.DENIED, null, 0))));

		assertThat(service.check(new ConsentCheckRequest(1001L, List.of("P-REM"))).results().get(0).allowed())
				.isTrue();
		verify(purposes, never()).findByBeneficiaryRegIdAndCurrentTrue(any());
		assertThat(ConsentCheckService.reason(PurposeStatus.SUPERSEDED)).isEqualTo("CONSENT_NOT_FOUND");
	}
}
