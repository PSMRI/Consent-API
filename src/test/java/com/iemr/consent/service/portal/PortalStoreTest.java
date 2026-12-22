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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.iemr.consent.support.TestFixtures;

/** Feature 020: the portal's Redis state. */
class PortalStoreTest {

	private static final PortalChallenge CHALLENGE = new PortalChallenge("c1", "26122212345", "enc", 1);

	private StringRedisTemplate redis;

	private ValueOperations<String, String> values;

	private PortalStore store;

	@BeforeEach
	@SuppressWarnings("unchecked")
	void setUp() {
		redis = mock(StringRedisTemplate.class);
		values = mock(ValueOperations.class);
		when(redis.opsForValue()).thenReturn(values);
		store = new PortalStore(redis, TestFixtures.objectMapper());
	}

	@Test
	void challengesAreWrittenReadUpdatedAndDeleted() throws JsonProcessingException {
		String json = TestFixtures.objectMapper().writeValueAsString(CHALLENGE);
		store.saveChallenge(CHALLENGE, Duration.ofMinutes(10));
		verify(values).set("consent:portal:challenge:c1", json, Duration.ofMinutes(10));

		when(values.get("consent:portal:challenge:c1")).thenReturn(json);
		assertThat(store.findChallenge("c1")).contains(CHALLENGE);
		assertThat(store.findChallenge("none")).isEmpty();

		when(redis.getExpire("consent:portal:challenge:c1", TimeUnit.SECONDS)).thenReturn(42L);
		store.updateChallenge(CHALLENGE.failedAttempt());
		verify(values).set(eq("consent:portal:challenge:c1"), anyString(), eq(Duration.ofSeconds(42)));

		store.deleteChallenge("c1");
		verify(redis).delete("consent:portal:challenge:c1");
		assertThat(CHALLENGE.toString()).doesNotContain("enc", "26122212345");
	}

	@Test
	void anExpiredChallengeIsNotWrittenBack() {
		when(redis.getExpire(anyString(), eq(TimeUnit.SECONDS))).thenReturn(null).thenReturn(-2L);

		store.updateChallenge(CHALLENGE);
		store.updateChallenge(CHALLENGE);

		verify(values, never()).set(anyString(), anyString(), any(Duration.class));
	}

	@Test
	void unreadableOrUnwritableChallengesFail() throws JsonProcessingException {
		when(values.get("consent:portal:challenge:bad")).thenReturn("{not json");
		assertThatThrownBy(() -> store.findChallenge("bad")).isInstanceOf(IllegalStateException.class);

		ObjectMapper broken = mock(ObjectMapper.class);
		when(broken.writeValueAsString(any())).thenThrow(new JsonProcessingException("x") {
			private static final long serialVersionUID = 1L;
		});
		assertThatThrownBy(() -> new PortalStore(redis, broken).saveChallenge(CHALLENGE, Duration.ofMinutes(1)))
				.isInstanceOf(IllegalStateException.class);
	}

	@Test
	void tokensKeepTheConsentTheyOpen() {
		store.saveToken("hash", "26122212345", Duration.ofMinutes(15));
		verify(values).set("consent:portal:token:hash", "26122212345", Duration.ofMinutes(15));

		when(values.get("consent:portal:token:hash")).thenReturn("26122212345");
		assertThat(store.tokenConsent("hash")).contains("26122212345");
		assertThat(store.tokenConsent("other")).isEmpty();
	}

	@Test
	void countsStartTheirWindowOnTheFirstRequest() {
		when(values.increment("consent:portal:limit:k")).thenReturn(1L, 2L, null);

		assertThat(store.count("k", Duration.ofHours(1))).isEqualTo(1);
		assertThat(store.count("k", Duration.ofHours(1))).isEqualTo(2);
		assertThat(store.count("k", Duration.ofHours(1))).isZero();
		verify(redis).expire("consent:portal:limit:k", Duration.ofHours(1));
	}
}
