/*
<<<<<<< Updated upstream
 * AMRIT – Accessible Medical Records via Integrated Technology
=======
 * AMRIT – Accessible Medical Records via Integrated Technologies
>>>>>>> Stashed changes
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

package com.iemr.consent.service.access;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import com.iemr.consent.data.access.DataAccessLog;
import com.iemr.consent.model.access.AccessLogEvent;
import com.iemr.consent.model.access.AccessLogResult;
import com.iemr.consent.repository.access.DataAccessLogRepository;
import com.iemr.consent.utils.auth.AuthenticatedUser;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;
import com.iemr.consent.utils.idempotency.RequestHasher;
import com.iemr.consent.utils.response.FieldErrorDetail;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

/**
<<<<<<< Updated upstream
 * Feature 022. Each entry is validated and inserted on its own (one insert, its own transaction), so one bad entry
=======
 * Each entry is validated and inserted on its own (one insert, its own transaction), so one bad entry
>>>>>>> Stashed changes
 * never loses the others. The client event ID is the idempotency key per user: a resend with the same content is a
 * DUPLICATE with the first stored time and sequence; with other content it is refused ({@code STATE_CONFLICT}). Two
 * calls racing with the same entry meet at the unique key and the loser answers DUPLICATE. Nothing is ever updated.
 */
@Service
public class DataAccessLogServiceImpl implements DataAccessLogService {

	/** How far after server time a device clock may be. */
	static final Duration MAX_FUTURE_SKEW = Duration.ofMinutes(5);

	private static final Logger LOGGER = LoggerFactory.getLogger(DataAccessLogServiceImpl.class);

	private final DataAccessLogRepository repository;

	private final RequestHasher hasher;

	private final Validator validator;

	private final Clock clock;

	public DataAccessLogServiceImpl(DataAccessLogRepository repository, RequestHasher hasher, Validator validator,
			Clock clock) {
		this.repository = repository;
		this.hasher = hasher;
		this.validator = validator;
		this.clock = clock;
	}

	@Override
	public List<AccessLogResult> record(List<AccessLogEvent> events, String serviceLine, AuthenticatedUser user,
			String sourceIp) {
		return events.stream().map(event -> recordOne(event, serviceLine, user, sourceIp)).toList();
	}

	private AccessLogResult recordOne(AccessLogEvent event, String serviceLine, AuthenticatedUser user,
			String sourceIp) {
		try {
			validate(event);
			String hash = hasher.hash(event);
			DataAccessLog existing = repository.findByUserIdAndClientEventId(user.userId(), event.clientEventId())
					.orElse(null);
			if (existing != null) {
				return duplicate(existing, hash);
			}
			try {
				return AccessLogResult.accepted(repository.saveAndFlush(row(event, hash, serviceLine, user,
						sourceIp)));
			} catch (DataIntegrityViolationException e) {
				DataAccessLog winner = repository.findByUserIdAndClientEventId(user.userId(), event.clientEventId())
						.orElseThrow(() -> e);
				return duplicate(winner, hash);
			}
		} catch (ConsentApiException e) {
			return AccessLogResult.rejected(event.clientEventId(), e);
		} catch (RuntimeException e) {
			LOGGER.error("Data access log entry failed ({})", e.getClass().getSimpleName());
			return AccessLogResult.rejected(event.clientEventId(), new ConsentApiException(ErrorCode.INTERNAL_ERROR));
		}
	}

	private static AccessLogResult duplicate(DataAccessLog existing, String hash) {
		if (!existing.getRequestHash().equals(hash)) {
			throw new ConsentApiException(ErrorCode.STATE_CONFLICT,
					"This clientEventId was already sent with different content");
		}
		return AccessLogResult.duplicate(existing);
	}

	private void validate(AccessLogEvent event) {
		List<FieldErrorDetail> details = new ArrayList<>(validator.validate(event).stream()
				.map(DataAccessLogServiceImpl::detail).toList());
		Instant latest = clock.instant().plus(MAX_FUTURE_SKEW);
		if (event.occurredAt() != null && event.occurredAt().isAfter(latest)) {
			details.add(new FieldErrorDetail("occurredAt", "must not be in the future"));
		}
		if (!details.isEmpty()) {
			details.sort(Comparator.comparing(FieldErrorDetail::field));
			throw new ConsentApiException(ErrorCode.VALIDATION_FAILED, null, null, details);
		}
	}

	private static FieldErrorDetail detail(ConstraintViolation<AccessLogEvent> violation) {
		return new FieldErrorDetail(violation.getPropertyPath().toString(), violation.getMessage());
	}

	private DataAccessLog row(AccessLogEvent event, String hash, String serviceLine, AuthenticatedUser user,
			String sourceIp) {
		DataAccessLog row = new DataAccessLog();
		row.setClientEventId(event.clientEventId());
		row.setUserId(user.userId());
		row.setBeneficiaryRegId(event.beneficiaryRegId());
		row.setServiceLine(serviceLine);
		row.setScreen(event.screen());
		row.setAction(event.action());
		row.setPurposeCode(event.purposeCode());
		row.setDecision(event.decision());
		row.setDenialReason(event.denialReason());
		row.setOccurredAt(event.occurredAt());
		row.setServerReceivedAt(clock.instant());
		row.setSourceIp(sourceIp);
		row.setRequestHash(hash);
		row.setCreatedBy(user.auditName());
		return row;
	}
}
