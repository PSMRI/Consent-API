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

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.iemr.consent.config.RightsProperties;

/**
 * Redis cache of a patient's current decisions for the consent check (API 25), key
 * {@code consent:check:<benRegId>}. Any change to a patient's decisions clears it after the commit
 * ({@link ConsentCheckEviction}), so the next check is current; expiry is worked out at check time. Redis failures
 * never fail a check: the decisions are read from the database.
 */
@Component
public class ConsentCheckCache {

	static final String PREFIX = "consent:check:";

	private static final Logger LOGGER = LoggerFactory.getLogger(ConsentCheckCache.class);

	private static final TypeReference<List<CachedDecision>> DECISIONS = new TypeReference<>() {
	};

	private static volatile ConsentCheckCache current;

	private final StringRedisTemplate redis;

	private final ObjectMapper objectMapper;

	private final Duration ttl;

	public ConsentCheckCache(StringRedisTemplate redis, ObjectMapper objectMapper, RightsProperties settings) {
		this.redis = redis;
		this.objectMapper = objectMapper;
		this.ttl = Duration.ofSeconds(settings.checkCacheSeconds());
		use(this);
	}

	/** The cache the entity listener clears; {@code null} outside a running application. */
	static ConsentCheckCache current() {
		return current;
	}

	static void use(ConsentCheckCache cache) {
		current = cache;
	}

	/** The cached decisions, if any. */
	public Optional<List<CachedDecision>> get(Long benRegId) {
		if (ttl.isZero()) {
			return Optional.empty();
		}
		try {
			String json = redis.opsForValue().get(PREFIX + benRegId);
			return json == null ? Optional.empty() : Optional.of(objectMapper.readValue(json, DECISIONS));
		} catch (Exception e) {
			LOGGER.warn("Consent check cache read failed ({})", e.getClass().getSimpleName());
			return Optional.empty();
		}
	}

	public void put(Long benRegId, List<CachedDecision> decisions) {
		if (ttl.isZero()) {
			return;
		}
		try {
			redis.opsForValue().set(PREFIX + benRegId, objectMapper.writeValueAsString(decisions), ttl);
		} catch (Exception e) {
			LOGGER.warn("Consent check cache write failed ({})", e.getClass().getSimpleName());
		}
	}

	/** Clears the patient's entry now, and again after the current transaction commits. */
	public void evict(Long benRegId) {
		delete(benRegId);
		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					delete(benRegId);
				}
			});
		}
	}

	private void delete(Long benRegId) {
		try {
			redis.delete(PREFIX + benRegId);
		} catch (Exception e) {
			LOGGER.warn("Consent check cache clear failed ({})", e.getClass().getSimpleName());
		}
	}
}
