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

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Redis state of the beneficiary portal (feature 020): OTP challenges, view tokens (only their SHA-256 is a key) and
 * rate-limit counters. Nothing here is written to the database.
 */
@Component
public class PortalStore {

	static final String CHALLENGE_PREFIX = "consent:portal:challenge:";

	static final String TOKEN_PREFIX = "consent:portal:token:";

	static final String LIMIT_PREFIX = "consent:portal:limit:";

	private final StringRedisTemplate redis;

	private final ObjectMapper objectMapper;

	public PortalStore(StringRedisTemplate redis, ObjectMapper objectMapper) {
		this.redis = redis;
		this.objectMapper = objectMapper;
	}

	public void saveChallenge(PortalChallenge challenge, Duration ttl) {
		redis.opsForValue().set(CHALLENGE_PREFIX + challenge.challengeId(), write(challenge), ttl);
	}

	public Optional<PortalChallenge> findChallenge(String challengeId) {
		String json = redis.opsForValue().get(CHALLENGE_PREFIX + challengeId);
		if (json == null) {
			return Optional.empty();
		}
		try {
			return Optional.of(objectMapper.readValue(json, PortalChallenge.class));
		} catch (JsonProcessingException e) {
			throw new IllegalStateException("Portal challenge could not be read", e);
		}
	}

	/** Stores a changed challenge, keeping its remaining lifetime. */
	public void updateChallenge(PortalChallenge challenge) {
		Long seconds = redis.getExpire(CHALLENGE_PREFIX + challenge.challengeId(), TimeUnit.SECONDS);
		if (seconds != null && seconds > 0) {
			saveChallenge(challenge, Duration.ofSeconds(seconds));
		}
	}

	public void deleteChallenge(String challengeId) {
		redis.delete(CHALLENGE_PREFIX + challengeId);
	}

	public void saveToken(String tokenSha256, String consentId, Duration ttl) {
		redis.opsForValue().set(TOKEN_PREFIX + tokenSha256, consentId, ttl);
	}

	/** @return the consent a view token opens, while it is valid */
	public Optional<String> tokenConsent(String tokenSha256) {
		return Optional.ofNullable(redis.opsForValue().get(TOKEN_PREFIX + tokenSha256));
	}

	/**
	 * Counts one more request in a fixed window.
	 *
	 * @return the number of requests in the window, this one included
	 */
	public long count(String key, Duration window) {
		String redisKey = LIMIT_PREFIX + key;
		Long count = redis.opsForValue().increment(redisKey);
		if (count == null) {
			return 0;
		}
		if (count == 1) {
			redis.expire(redisKey, window);
		}
		return count;
	}

	private String write(PortalChallenge challenge) {
		try {
			return objectMapper.writeValueAsString(challenge);
		} catch (JsonProcessingException e) {
			throw new IllegalStateException("Portal challenge could not be written", e);
		}
	}
}
