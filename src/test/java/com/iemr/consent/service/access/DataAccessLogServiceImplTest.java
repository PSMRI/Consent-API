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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;

import com.iemr.consent.data.access.AccessAction;
import com.iemr.consent.data.access.AccessDecision;
import com.iemr.consent.data.access.DataAccessLog;
import com.iemr.consent.model.access.AccessLogEvent;
import com.iemr.consent.model.access.AccessLogResult;
import com.iemr.consent.model.access.AccessLogStatus;
import com.iemr.consent.repository.access.DataAccessLogRepository;
import com.iemr.consent.support.ConsentFixtures;
import com.iemr.consent.support.LogCapture;
import com.iemr.consent.support.TestFixtures;
import com.iemr.consent.utils.idempotency.RequestHasher;

import jakarta.validation.Validation;

class DataAccessLogServiceImplTest {

	private static final String EVENT_ID = "6f1c2a8e-0000-4000-8000-000000000001";

	private static final Instant OCCURRED = TestFixtures.NOW.minusSeconds(86_400);

	@RegisterExtension
	final LogCapture logs = new LogCapture();

	private final RequestHasher hasher = new RequestHasher(TestFixtures.objectMapper());

	private DataAccessLogRepository repository;

	private DataAccessLogServiceImpl service;

	private final List<DataAccessLog> saved = new ArrayList<>();

	@BeforeEach
	void setUp() {
		repository = mock(DataAccessLogRepository.class);
		when(repository.findByUserIdAndClientEventId(any(), any())).thenReturn(Optional.empty());
		when(repository.saveAndFlush(any())).thenAnswer(inv -> {
			DataAccessLog row = inv.getArgument(0);
			row.setDataAccessLogId(100L + saved.size());
			saved.add(row);
			return row;
		});
		service = new DataAccessLogServiceImpl(repository, hasher,
				Validation.buildDefaultValidatorFactory().getValidator(), TestFixtures.CLOCK);
	}

	private static AccessLogEvent view(String id) {
		return new AccessLogEvent(id, 1001L, "ANC_VISIT", AccessAction.VIEW, "P-REG", AccessDecision.ALLOWED, null,
				OCCURRED);
	}

	private static AccessLogEvent denied(String id) {
		return new AccessLogEvent(id, 1001L, "CASE_SHEET", AccessAction.PRINT, null, AccessDecision.DENIED,
				"CONSENT_WITHDRAWN", OCCURRED);
	}

	private List<AccessLogResult> record(AccessLogEvent... events) {
		return service.record(List.of(events), "FLW", ConsentFixtures.WORKER, "10.0.0.1");
	}

	@Test
	void storesEachEntryWithTheLoggedInUserAndServerTime() {
		List<AccessLogResult> results = record(view(EVENT_ID), denied("evt-00000002"));

		assertThat(results).extracting(AccessLogResult::status)
				.containsExactly(AccessLogStatus.ACCEPTED, AccessLogStatus.ACCEPTED);
		assertThat(results).extracting(AccessLogResult::serverSeq).containsExactly(100L, 101L);
		assertThat(results.get(0).clientEventId()).isEqualTo(EVENT_ID);
		assertThat(results.get(0).serverReceivedAt()).isEqualTo(TestFixtures.NOW);
		DataAccessLog row = saved.get(0);
		assertThat(row.getUserId()).isEqualTo(42L);
		assertThat(row.getCreatedBy()).isEqualTo("worker42");
		assertThat(row.getBeneficiaryRegId()).isEqualTo(1001L);
		assertThat(row.getServiceLine()).isEqualTo("FLW");
		assertThat(row.getScreen()).isEqualTo("ANC_VISIT");
		assertThat(row.getAction()).isEqualTo(AccessAction.VIEW);
		assertThat(row.getPurposeCode()).isEqualTo("P-REG");
		assertThat(row.getDecision()).isEqualTo(AccessDecision.ALLOWED);
		assertThat(row.getDenialReason()).isNull();
		assertThat(row.getOccurredAt()).isEqualTo(OCCURRED);
		assertThat(row.getServerReceivedAt()).isEqualTo(TestFixtures.NOW);
		assertThat(row.getSourceIp()).isEqualTo("10.0.0.1");
		assertThat(row.getRequestHash()).isEqualTo(hasher.hash(view(EVENT_ID)));
		assertThat(saved.get(1).getAction()).isEqualTo(AccessAction.PRINT);
		assertThat(saved.get(1).getDenialReason()).isEqualTo("CONSENT_WITHDRAWN");
	}

	@Test
	void aResendIsADuplicateWithTheFirstTimeAndSequence() {
		DataAccessLog first = stored(view(EVENT_ID));
		when(repository.findByUserIdAndClientEventId(42L, EVENT_ID)).thenReturn(Optional.of(first));

		AccessLogResult result = record(view(EVENT_ID)).get(0);

		assertThat(result.status()).isEqualTo(AccessLogStatus.DUPLICATE);
		assertThat(result.serverSeq()).isEqualTo(7L);
		assertThat(result.serverReceivedAt()).isEqualTo(OCCURRED);
		verify(repository, never()).saveAndFlush(any());
	}

	@Test
	void aResendWithOtherContentIsRefused() {
		DataAccessLog first = stored(view(EVENT_ID));
		when(repository.findByUserIdAndClientEventId(42L, EVENT_ID)).thenReturn(Optional.of(first));

		AccessLogResult result = record(denied(EVENT_ID)).get(0);

		assertThat(result.status()).isEqualTo(AccessLogStatus.REJECTED);
		assertThat(result.errorCode()).isEqualTo("STATE_CONFLICT");
		assertThat(result.serverSeq()).isNull();
		verify(repository, never()).saveAndFlush(any());
	}

	@Test
	void aRaceOnTheSameEntryAnswersDuplicate() {
		DataAccessLog winner = stored(view(EVENT_ID));
		when(repository.findByUserIdAndClientEventId(42L, EVENT_ID)).thenReturn(Optional.empty(),
				Optional.of(winner));
		doThrow(new DataIntegrityViolationException("uk")).when(repository).saveAndFlush(any());

		assertThat(record(view(EVENT_ID)).get(0).status()).isEqualTo(AccessLogStatus.DUPLICATE);
	}

	@Test
	void anUnexplainedInsertFailureIsAnInternalErrorLoggedByClassOnly() {
		doThrow(new DataIntegrityViolationException("secret 1001")).when(repository).saveAndFlush(any());

		AccessLogResult result = record(view(EVENT_ID)).get(0);

		assertThat(result.status()).isEqualTo(AccessLogStatus.REJECTED);
		assertThat(result.errorCode()).isEqualTo("INTERNAL_ERROR");
		assertThat(logs.messages()).anyMatch(m -> m.contains("DataIntegrityViolationException"));
		logs.assertNoneContain("secret", "1001");
	}

	@Test
	void invalidEntriesAreRefusedOneByOneAndTheOthersStored() {
		AccessLogEvent bad = new AccessLogEvent("short", -1L, "ANC VISIT", null, null, AccessDecision.ALLOWED,
				"WHY", TestFixtures.NOW.plusSeconds(3600));

		List<AccessLogResult> results = record(bad, view(EVENT_ID));

		assertThat(results.get(0).status()).isEqualTo(AccessLogStatus.REJECTED);
		assertThat(results.get(0).errorCode()).isEqualTo("VALIDATION_FAILED");
		assertThat(results.get(0).details()).extracting(d -> d.field()).containsExactly("action",
				"beneficiaryRegId", "clientEventId", "denialReasonMatchingDecision", "occurredAt", "screen");
		assertThat(results.get(1).status()).isEqualTo(AccessLogStatus.ACCEPTED);
		assertThat(saved).hasSize(1);
	}

	@Test
	void aDeniedEntryNeedsItsReasonAndDeviceTimeSlightlyAheadIsAccepted() {
		AccessLogEvent noReason = new AccessLogEvent(EVENT_ID, 1001L, "ANC_VISIT", AccessAction.EDIT, null,
				AccessDecision.DENIED, null, TestFixtures.NOW.plus(DataAccessLogServiceImpl.MAX_FUTURE_SKEW));

		AccessLogResult result = record(noReason).get(0);

		assertThat(result.details()).extracting(d -> d.field()).containsExactly("denialReasonMatchingDecision");
		AccessLogEvent missing = new AccessLogEvent(EVENT_ID, null, null, null, null, null, null, null);
		assertThat(record(missing).get(0).details()).extracting(d -> d.field()).containsExactly("action",
				"beneficiaryRegId", "decision", "occurredAt", "screen");
	}

	private DataAccessLog stored(AccessLogEvent event) {
		DataAccessLog row = new DataAccessLog();
		row.setDataAccessLogId(7L);
		row.setClientEventId(event.clientEventId());
		row.setServerReceivedAt(OCCURRED);
		row.setRequestHash(hasher.hash(event));
		return row;
	}

	@Test
	void savesTheRowItBuilt() {
		record(view(EVENT_ID));
		ArgumentCaptor<DataAccessLog> row = ArgumentCaptor.forClass(DataAccessLog.class);
		verify(repository).saveAndFlush(row.capture());
		assertThat(row.getValue().getClientEventId()).isEqualTo(EVENT_ID);
	}
}
