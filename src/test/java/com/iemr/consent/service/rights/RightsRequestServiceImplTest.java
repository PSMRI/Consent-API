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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import com.iemr.consent.data.consent.Consent;
import com.iemr.consent.data.rights.RightsChannel;
import com.iemr.consent.data.rights.RightsDecision;
import com.iemr.consent.data.rights.RightsRequest;
import com.iemr.consent.data.rights.RightsRequestType;
import com.iemr.consent.data.rights.RightsStatus;
import com.iemr.consent.model.rights.ErasureRequest;
import com.iemr.consent.model.rights.RightsCompletionRequest;
import com.iemr.consent.model.rights.RightsDecisionRequest;
import com.iemr.consent.model.rights.RightsRequestDetail;
import com.iemr.consent.model.rights.RightsRequestPage;
import com.iemr.consent.repository.consent.BeneficiaryName;
import com.iemr.consent.repository.consent.ConsentRepository;
import com.iemr.consent.repository.rights.RightsRequestRepository;
import com.iemr.consent.service.audit.AuditLogService;
import com.iemr.consent.support.ConsentFixtures;
import com.iemr.consent.support.TestFixtures;
import com.iemr.consent.utils.crypto.FieldEncryptor;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;

/** Erasure requests, the patient's list and the review queue (A11–A14). */
class RightsRequestServiceImplTest {

	private static final Instant NOW = Instant.parse("2026-12-23T05:00:00Z");

	private static final String REF = "RR26122312345";

	private final FieldEncryptor encryptor = new FieldEncryptor(TestFixtures.consentProperties());

	private RightsRequestRepository repository;

	private RightsRequestWriter writer;

	private ConsentRepository consents;

	private AuditLogService audit;

	private RightsRequestServiceImpl service;

	@BeforeEach
	void setUp() {
		repository = mock(RightsRequestRepository.class);
		writer = mock(RightsRequestWriter.class);
		consents = mock(ConsentRepository.class);
		audit = mock(AuditLogService.class);
		when(repository.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
		service = new RightsRequestServiceImpl(repository, writer, consents, encryptor, audit,
				Clock.fixed(NOW, ZoneOffset.UTC));
	}

	private RightsRequest request(RightsStatus status, Instant dueAt) {
		RightsRequest r = new RightsRequest();
		r.setReferenceNo(REF);
		r.setRequestType(RightsRequestType.ERASURE);
		r.setChannel(RightsChannel.STAFF);
		r.setBeneficiaryRegId(1001L);
		r.setPurposeCodes("P-REM,P-SHR");
		r.setStatus(status);
		r.setRaisedAt(NOW.minusSeconds(60));
		r.setDueAt(dueAt);
		r.setRemarksEncrypted(encryptor.encrypt("delete my data"));
		return r;
	}

	private static BeneficiaryName name() {
		return new BeneficiaryName() {

			@Override
			public String getFirstName() {
				return "Ramesh";
			}

			@Override
			public String getMiddleName() {
				return null;
			}

			@Override
			public String getLastName() {
				return "Kumar";
			}
		};
	}

	@Test
	@DisplayName("API 24: staff raise once per key; the same key for another patient conflicts")
	void staffRaiseOnce() {
		RightsRequest stored = request(RightsStatus.OPEN, NOW.plusSeconds(60));
		when(repository.findBySourceKey("E:42:key")).thenReturn(Optional.empty());
		when(writer.raiseErasure(any(), eq("ip"))).thenReturn(stored);
		ErasureRequest body = new ErasureRequest(1001L, List.of("P-REM"), "asked", "MMU", 1714, 7);

		assertThat(service.raiseErasure(body, "key", ConsentFixtures.WORKER, "ip").referenceNo()).isEqualTo(REF);
		ArgumentCaptor<ErasureInput> input = ArgumentCaptor.forClass(ErasureInput.class);
		verify(writer).raiseErasure(input.capture(), eq("ip"));
		assertThat(input.getValue().channel()).isEqualTo(RightsChannel.STAFF);
		assertThat(input.getValue().requestedBy()).isEqualTo(42L);
		assertThat(input.getValue().createdBy()).isEqualTo("worker42");

		when(repository.findBySourceKey("E:42:key")).thenReturn(Optional.of(stored));
		assertThat(service.raiseErasure(body, "key", ConsentFixtures.WORKER, "ip").purposeCodes())
				.containsExactly("P-REM", "P-SHR");
		assertCode(() -> service.raiseErasure(new ErasureRequest(2002L, null, null, null, null, null), "key",
				ConsentFixtures.WORKER, "ip"), ErrorCode.STATE_CONFLICT);
	}

	@Test
	@DisplayName("A request raised at the same moment with the same key returns the winner")
	void raceOnTheSameKey() {
		RightsRequest stored = request(RightsStatus.OPEN, NOW.plusSeconds(60));
		when(repository.findBySourceKey("E:42:key")).thenReturn(Optional.empty(), Optional.of(stored));
		when(writer.raiseErasure(any(), any())).thenThrow(new DataIntegrityViolationException("duplicate"));
		ErasureRequest body = new ErasureRequest(1001L, null, null, null, null, null);

		assertThat(service.raiseErasure(body, "key", ConsentFixtures.WORKER, "ip").referenceNo()).isEqualTo(REF);

		when(repository.findBySourceKey("E:42:key")).thenReturn(Optional.empty());
		assertCode(() -> service.raiseErasure(body, "key", ConsentFixtures.WORKER, "ip"), ErrorCode.STATE_CONFLICT);
	}

	@Test
	@DisplayName("P5: the portal request copies the consent's context and is raised as the beneficiary")
	void portalRaise() {
		Consent consent = new Consent();
		consent.setConsentId("26122212345");
		consent.setBeneficiaryRegId(1001L);
		consent.setServiceLine("MMU");
		when(consents.findById("26122212345")).thenReturn(Optional.of(consent));
		when(repository.findBySourceKey("E:0:key")).thenReturn(Optional.empty());
		when(writer.raiseErasure(any(), any())).thenReturn(request(RightsStatus.OPEN, NOW));

		service.raiseFromPortal("26122212345", "please", "key", "ip");

		ArgumentCaptor<ErasureInput> input = ArgumentCaptor.forClass(ErasureInput.class);
		verify(writer).raiseErasure(input.capture(), eq("ip"));
		assertThat(input.getValue().channel()).isEqualTo(RightsChannel.PORTAL);
		assertThat(input.getValue().requestedBy()).isZero();
		assertThat(input.getValue().consentId()).isEqualTo("26122212345");
		assertThat(input.getValue().serviceLine()).isEqualTo("MMU");
		when(consents.findById("x")).thenReturn(Optional.empty());
		assertCode(() -> service.raiseFromPortal("x", null, "key", "ip"), ErrorCode.NOT_FOUND);
	}

	@Test
	@DisplayName("API 26 and P3: newest first; the portal sees only erasure requests")
	void forPatient() {
		RightsRequest review = request(RightsStatus.OPEN, NOW);
		review.setRequestType(RightsRequestType.WITHDRAWAL_REVIEW);
		review.setPurposeCodes(null);
		when(repository.findByBeneficiaryRegIdOrderByRaisedAtDesc(1001L))
				.thenReturn(List.of(review, request(RightsStatus.OPEN, NOW)));

		assertThat(service.forPatient(1001L, false)).hasSize(2).first()
				.satisfies(v -> assertThat(v.purposeCodes()).isEmpty());
		assertThat(service.forPatient(1001L, true)).singleElement()
				.satisfies(v -> assertThat(v.requestType()).isEqualTo(RightsRequestType.ERASURE));
	}

	@Test
	@DisplayName("A11: the queue marks open requests past their due date as overdue")
	void search() {
		RightsRequest late = request(RightsStatus.OPEN, NOW.minusSeconds(1));
		RightsRequest closedLate = request(RightsStatus.CLOSED, NOW.minusSeconds(1));
		when(repository.search(RightsStatus.OPEN, null, PageRequest.of(1, 10)))
				.thenReturn(new PageImpl<>(List.of(late, closedLate), PageRequest.of(1, 10), 12));

		RightsRequestPage page = service.search(RightsStatus.OPEN, null, 1, 10);

		assertThat(page.total()).isEqualTo(12);
		assertThat(page.items()).extracting(s -> s.overdue()).containsExactly(true, false);
	}

	@Test
	@DisplayName("A12: the reviewer sees the name and decrypted remarks; the read is audited")
	void detail() {
		when(repository.findByReferenceNo(REF)).thenReturn(Optional.of(request(RightsStatus.OPEN, NOW)));
		when(consents.findBeneficiaryName(1001L)).thenReturn(Optional.of(name()));

		RightsRequestDetail detail = service.detail(REF, ConsentFixtures.WORKER, "ip");

		assertThat(detail.beneficiaryName()).isEqualTo("Ramesh Kumar");
		assertThat(detail.remarks()).isEqualTo("delete my data");
		assertThat(detail.toString()).doesNotContain("delete my data").doesNotContain("Ramesh");
		verify(audit).append(AuditLogService.RIGHTS_REQUEST_VIEWED, null, 1001L, "ref:" + REF, "OPEN", 42L, "ip");
		when(repository.findByReferenceNo("RR00000000000")).thenReturn(Optional.empty());
		assertCode(() -> service.detail("RR00000000000", ConsentFixtures.WORKER, "ip"), ErrorCode.NOT_FOUND);
	}

	@Test
	@DisplayName("A13: KEEP closes with the legal reason; DELETE waits for completion; a repeat changes nothing")
	void decide() {
		RightsRequest keep = request(RightsStatus.OPEN, NOW);
		when(repository.findLockedByReferenceNo(REF)).thenReturn(Optional.of(keep));

		RightsRequestDetail kept = service.decide(REF,
				new RightsDecisionRequest(RightsDecision.KEEP, " Clinical records: 3 years ", " noted "),
				ConsentFixtures.WORKER, "ip");

		assertThat(kept.status()).isEqualTo(RightsStatus.CLOSED);
		assertThat(kept.legalReason()).isEqualTo("Clinical records: 3 years");
		assertThat(kept.decisionNote()).isEqualTo("noted");
		assertThat(kept.decidedBy()).isEqualTo(42L);
		assertThat(kept.decidedAt()).isEqualTo(NOW);
		assertThat(keep.getModifiedBy()).isEqualTo("worker42");
		verify(audit).append(AuditLogService.RIGHTS_REQUEST_DECIDED, null, 1001L, "ref:" + REF + ";decision:KEEP",
				"CLOSED", 42L, "ip");

		assertThat(service.decide(REF, new RightsDecisionRequest(RightsDecision.KEEP, "x", null),
				ConsentFixtures.WORKER, "ip").status()).isEqualTo(RightsStatus.CLOSED);
		assertCode(() -> service.decide(REF, new RightsDecisionRequest(RightsDecision.DELETE, null, null),
				ConsentFixtures.WORKER, "ip"), ErrorCode.STATE_CONFLICT);

		RightsRequest delete = request(RightsStatus.OPEN, NOW);
		when(repository.findLockedByReferenceNo(REF)).thenReturn(Optional.of(delete));
		RightsRequestDetail pending = service.decide(REF, new RightsDecisionRequest(RightsDecision.DELETE, " ", null),
				ConsentFixtures.WORKER, "ip");
		assertThat(pending.status()).isEqualTo(RightsStatus.ACTION_PENDING);
		assertThat(pending.legalReason()).isNull();
		assertThat(pending.decisionNote()).isNull();
	}

	@Test
	@DisplayName("A14: only ACTION_PENDING completes; a repeat changes nothing")
	void complete() {
		RightsRequest pending = request(RightsStatus.ACTION_PENDING, NOW);
		pending.setDecision(RightsDecision.ANONYMISE);
		when(repository.findLockedByReferenceNo(REF)).thenReturn(Optional.of(pending));

		RightsRequestDetail done = service.complete(REF, new RightsCompletionRequest("Anonymised in MMU and TM"),
				ConsentFixtures.WORKER, "ip");

		assertThat(done.status()).isEqualTo(RightsStatus.CLOSED);
		assertThat(done.completionNote()).isEqualTo("Anonymised in MMU and TM");
		assertThat(done.completedBy()).isEqualTo(42L);
		assertThat(done.completedAt()).isEqualTo(NOW);
		verify(audit).append(AuditLogService.RIGHTS_REQUEST_COMPLETED, null, 1001L, "ref:" + REF, "CLOSED", 42L, "ip");
		assertThat(service.complete(REF, new RightsCompletionRequest("again"), ConsentFixtures.WORKER, "ip")
				.completionNote()).isEqualTo("Anonymised in MMU and TM");

		when(repository.findLockedByReferenceNo(REF)).thenReturn(Optional.of(request(RightsStatus.OPEN, NOW)));
		assertCode(() -> service.complete(REF, new RightsCompletionRequest("x"), ConsentFixtures.WORKER, "ip"),
				ErrorCode.STATE_CONFLICT);
		when(repository.findLockedByReferenceNo(REF)).thenReturn(Optional.empty());
		assertCode(() -> service.complete(REF, new RightsCompletionRequest("x"), ConsentFixtures.WORKER, "ip"),
				ErrorCode.NOT_FOUND);
		verify(repository, never()).saveAndFlush(eq(null));
		verify(audit, never()).append(eq("x"), anyString(), any(), anyString(), anyString(), any(), anyString());
	}

	private static void assertCode(Executable call, ErrorCode code) {
		assertThatThrownBy(call::execute).isInstanceOfSatisfying(ConsentApiException.class,
				e -> assertThat(e.getErrorCode()).isEqualTo(code));
	}

	@Test
	void everyCallThatWritesTheAuditLogRunsInATransaction() throws Exception {
		for (String name : List.of("detail", "decide", "complete")) {
			java.lang.reflect.Method method = java.util.Arrays.stream(RightsRequestServiceImpl.class.getMethods())
					.filter(m -> m.getName().equals(name)).findFirst().orElseThrow();
			assertThat(method.isAnnotationPresent(org.springframework.transaction.annotation.Transactional.class))
					.as(name).isTrue();
		}
	}
}
