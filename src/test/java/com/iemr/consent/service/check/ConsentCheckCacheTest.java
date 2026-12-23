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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.iemr.consent.config.RightsProperties;
import com.iemr.consent.data.consent.ConsentPurpose;
import com.iemr.consent.data.consent.PurposeStatus;
import com.iemr.consent.support.TestFixtures;

/** The consent check cache: read, write, clear after commit, and never fail a check. */
class ConsentCheckCacheTest {

	private StringRedisTemplate redis;

	private ValueOperations<String, String> values;

	private ConsentCheckCache cache;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() {
		redis = mock(StringRedisTemplate.class);
		values = mock(ValueOperations.class);
		when(redis.opsForValue()).thenReturn(values);
		cache = new ConsentCheckCache(redis, TestFixtures.objectMapper(), RightsProperties.DEFAULTS);
	}

	@AfterEach
	void reset() {
		ConsentCheckCache.use(null);
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.clearSynchronization();
		}
	}

	@Test
	void writesAndReadsTheDecisions() {
		List<CachedDecision> decisions = List.of(new CachedDecision("P-REM", PurposeStatus.GRANTED, null, 1));
		cache.put(1001L, decisions);
		verify(values).set(eq("consent:check:1001"), anyString(), eq(Duration.ofSeconds(300)));

		when(values.get("consent:check:1001"))
				.thenReturn("[{\"purposeCode\":\"P-REM\",\"status\":\"GRANTED\",\"versionNo\":1}]");
		assertThat(cache.get(1001L)).contains(decisions);
		when(values.get("consent:check:1001")).thenReturn(null);
		assertThat(cache.get(1001L)).isEmpty();
	}

	@Test
	void redisFailuresNeverFailACheck() {
		when(values.get(anyString())).thenThrow(new RedisConnectionFailureException("down"));
		doThrow(new RedisConnectionFailureException("down")).when(values).set(anyString(), anyString(), any());
		when(redis.delete(anyString())).thenThrow(new RedisConnectionFailureException("down"));

		assertThat(cache.get(1001L)).isEmpty();
		cache.put(1001L, List.of());
		cache.evict(1001L);
	}

	@Test
	void evictsNowAndAfterCommit() {
		TransactionSynchronizationManager.initSynchronization();
		cache.evict(1001L);
		verify(redis).delete("consent:check:1001");
		for (TransactionSynchronization sync : TransactionSynchronizationManager.getSynchronizations()) {
			sync.afterCommit();
		}
		verify(redis, times(2)).delete("consent:check:1001");
	}

	@Test
	void aZeroLifetimeTurnsTheCacheOff() {
		ConsentCheckCache off = new ConsentCheckCache(redis, TestFixtures.objectMapper(),
				new RightsProperties(30, "0 */15 * * * ?", 90, 0));
		assertThat(off.get(1001L)).isEmpty();
		off.put(1001L, List.of());
		verifyNoInteractions(values);
	}

	@Test
	void aChangedDecisionClearsThePatientsEntry() {
		ConsentPurpose decision = new ConsentPurpose();
		decision.setBeneficiaryRegId(1001L);
		new ConsentCheckEviction().changed(decision);
		verify(redis).delete("consent:check:1001");

		new ConsentCheckEviction().changed(new ConsentPurpose());
		ConsentCheckCache.use(null);
		new ConsentCheckEviction().changed(decision);
		verify(redis, times(1)).delete("consent:check:1001");
		assertThat(ConsentCheckCache.current()).isNull();
	}
}
