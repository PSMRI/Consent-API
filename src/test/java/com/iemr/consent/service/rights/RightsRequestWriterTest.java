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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.iemr.consent.config.RightsProperties;
import com.iemr.consent.config.SyncProperties;
import com.iemr.consent.data.AuditColumns;
import com.iemr.consent.data.consent.Consent;
import com.iemr.consent.data.rights.RightsChannel;
import com.iemr.consent.data.rights.RightsRequest;
import com.iemr.consent.data.rights.RightsRequestType;
import com.iemr.consent.data.rights.RightsStatus;
import com.iemr.consent.repository.rights.RightsRequestRepository;
import com.iemr.consent.service.audit.AuditLogService;
import com.iemr.consent.service.sync.SyncOrigin;
import com.iemr.consent.support.TestFixtures;
import com.iemr.consent.utils.crypto.FieldEncryptor;

/** Opening withdrawal reviews and erasure requests. */
class RightsRequestWriterTest {

	private static final Instant NOW = Instant.parse("2026-12-23T05:00:00Z");

	private final FieldEncryptor encryptor = new FieldEncryptor(TestFixtures.consentProperties());

	private RightsRequestRepository repository;

	private AuditLogService audit;

	private RightsRequestWriter writer;

	@BeforeEach
	void setUp() {
		repository = mock(RightsRequestRepository.class);
		audit = mock(AuditLogService.class);
		when(repository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
		writer = new RightsRequestWriter(repository, audit, encryptor, RightsProperties.DEFAULTS,
				Clock.fixed(NOW, ZoneOffset.UTC));
	}

	@AfterEach
	void central() {
		SyncOrigin.use(null);
	}

	private static Consent withdrawal() {
		Consent event = new Consent();
		event.setConsentId("26122300001");
		event.setBeneficiaryRegId(1001L);
		event.setServiceLine("TM");
		event.setProviderServiceMapId(1714);
		event.setFacilityId(7);
		return event;
	}

	@Test
	void opensOneReviewPerWithdrawal() {
		when(repository.findBySourceKey("W:26122300001")).thenReturn(Optional.empty());

		writer.openWithdrawalReview(withdrawal(), List.of("P-SHR", "P-REM"), "203.0.113.7");

		ArgumentCaptor<RightsRequest> saved = ArgumentCaptor.forClass(RightsRequest.class);
		verify(repository).saveAndFlush(saved.capture());
		RightsRequest review = saved.getValue();
		assertThat(review.getReferenceNo()).matches("RR261223[0-9]{5}");
		assertThat(review.getRequestType()).isEqualTo(RightsRequestType.WITHDRAWAL_REVIEW);
		assertThat(review.getChannel()).isEqualTo(RightsChannel.SYSTEM);
		assertThat(review.getPurposeCodes()).isEqualTo("P-REM,P-SHR");
		assertThat(review.getStatus()).isEqualTo(RightsStatus.OPEN);
		assertThat(review.getDueAt()).isEqualTo(NOW.plusSeconds(30L * 86_400));
		assertThat(review.getServiceLine()).isEqualTo("TM");
		assertThat(review.getProviderServiceMapId()).isEqualTo(1714);
		assertThat(review.getFacilityId()).isEqualTo(7);
		assertThat(review.getRequestedBy()).isNull();
		assertThat(review.getCreatedBy()).isEqualTo(AuditColumns.SYSTEM_USER);
		verify(audit).append(AuditLogService.RIGHTS_REQUEST_RAISED, "26122300001", 1001L,
				"ref:" + review.getReferenceNo() + ";type:WITHDRAWAL_REVIEW;channel:SYSTEM", "OPEN", null,
				"203.0.113.7");
	}

	@Test
	void aReviewIsNotOpenedTwiceNorOnAVan() {
		when(repository.findBySourceKey("W:26122300001")).thenReturn(Optional.of(new RightsRequest()));
		writer.openWithdrawalReview(withdrawal(), List.of("P-REM"), null);

		SyncOrigin.use(new SyncProperties(5, 6, "KA-01", "", 200, 30000));
		writer.openWithdrawalReview(withdrawal(), List.of("P-REM"), null);

		verify(repository, never()).saveAndFlush(any());
	}

	@Test
	void raisesAnErasureRequestWithEncryptedRemarks() {
		RightsRequest saved = writer.raiseErasure(new ErasureInput(RightsChannel.STAFF, "E:42:key", 1001L, null,
				List.of(), "  asked at the desk ", "MMU", 1714, 7, 42L, "worker42"), "ip");

		assertThat(saved.getRequestType()).isEqualTo(RightsRequestType.ERASURE);
		assertThat(saved.getPurposeCodes()).isNull();
		assertThat(encryptor.decrypt(saved.getRemarksEncrypted())).isEqualTo("asked at the desk");
		assertThat(saved.getRequestedBy()).isEqualTo(42L);
		assertThat(saved.getCreatedBy()).isEqualTo("worker42");
		verify(audit).append(anyString(), any(), any(), anyString(), anyString(), any(), anyString());

		RightsRequest blank = writer.raiseErasure(new ErasureInput(RightsChannel.PORTAL, "E:0:key", 1001L,
				"26122212345", null, " ", null, null, null, 0L, "beneficiary-portal"), "ip");
		assertThat(blank.getRemarksEncrypted()).isNull();
		assertThat(blank.getConsentId()).isEqualTo("26122212345");
		assertThat(new ErasureInput(RightsChannel.PORTAL, "k", 1L, null, null, "secret", null, null, null, 0L, "x")
				.toString()).doesNotContain("secret");
	}

	@Test
	void referenceNumbersAreRedrawnWhenTaken() {
		Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
		assertThat(ReferenceNumbers.next(clock, ref -> false)).matches("RR261223[0-9]{5}");
		assertThatThrownBy(() -> ReferenceNumbers.next(clock, ref -> true)).isInstanceOf(IllegalStateException.class);
	}
}
