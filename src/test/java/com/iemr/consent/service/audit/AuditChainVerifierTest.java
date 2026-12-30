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

package com.iemr.consent.service.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import com.iemr.consent.config.SyncProperties;
import com.iemr.consent.data.audit.AuditLogEntry;
import com.iemr.consent.model.audit.AuditIntegrityReport;
import com.iemr.consent.model.audit.AuditProblem;
import com.iemr.consent.model.audit.AuditProblemType;
import com.iemr.consent.repository.audit.AuditLogRepository;
import com.iemr.consent.service.sync.SyncOrigin;
import com.iemr.consent.support.TestFixtures;

class AuditChainVerifierTest {

	private final AuditLogRepository repository = mock(AuditLogRepository.class);

	private final AuditChainVerifier verifier = new AuditChainVerifier(repository, TestFixtures.CLOCK);

	@AfterEach
	void central() {
		SyncOrigin.use(null);
	}

	private static AuditLogEntry genesis(long id) {
		AuditLogEntry e = new AuditLogEntry();
		e.setId(id);
		e.setAction(AuditChainVerifier.GENESIS);
		e.setPrevHash(AuditChainVerifier.NO_HASH);
		e.setEntryHash(AuditChainVerifier.GENESIS_HASH);
		return e;
	}

	private static AuditLogEntry entry(long id, String prevHash) {
		return entry(id, prevHash, TestFixtures.NOW.plusSeconds(id));
	}

	private static AuditLogEntry entry(long id, String prevHash, Instant createdAt) {
		AuditLogEntry e = new AuditLogEntry();
		e.setId(id);
		e.setAction(AuditLogService.CONSENT_CAPTURED);
		e.setConsentId("c-" + id);
		e.setBeneficiaryRegId(1001L);
		e.setPurpose("P-REG:GRANTED");
		e.setStatus("GRANTED");
		e.setInitiator(7L);
		e.setSourceIp("10.0.0.1");
		e.setCreatedAt(createdAt);
		e.setPrevHash(prevHash);
		e.setEntryHash(AuditLogServiceImpl.entryHash(prevHash, e));
		return e;
	}

	private static AuditLogEntry onVan(AuditLogEntry e, int vanId, Long serial) {
		e.setVanId(vanId);
		e.setVanSerialNo(serial);
		return e;
	}

	private void central(AuditLogEntry... rows) {
		when(repository.findByVanIdIsNullAndIdGreaterThanOrderByIdAsc(eq(0L), any())).thenReturn(List.of(rows));
	}

	@Test
	void intactCentralAndVanChainsPass() {
		AuditLogEntry e2 = entry(2, AuditChainVerifier.GENESIS_HASH);
		central(genesis(1), e2, entry(3, e2.getEntryHash()));
		AuditLogEntry v1 = onVan(entry(10, AuditChainVerifier.GENESIS_HASH), 5, 1L);
		AuditLogEntry v2 = onVan(entry(11, v1.getEntryHash()), 5, null);
		when(repository.findUploadedVanIds()).thenReturn(List.of(5));
		when(repository.findVanChainPage(eq(5), eq(0L), any())).thenReturn(List.of(v1, v2));

		AuditIntegrityReport report = verifier.verifyAll();

		assertThat(report.intact()).isTrue();
		assertThat(report.entriesChecked()).isEqualTo(5);
		assertThat(report.chainsChecked()).isEqualTo(2);
		assertThat(report.checkedAt()).isEqualTo(TestFixtures.NOW);
		assertThat(report.problems()).isEmpty();
		assertThat(report.problemsTruncated()).isFalse();
		verify(repository, never()).existsByEntryHashAndVanIdIsNull(anyString());
	}

	@Test
	void aChangedEntryIsDetected() {
		AuditLogEntry e2 = entry(2, AuditChainVerifier.GENESIS_HASH);
		AuditLogEntry e3 = entry(3, e2.getEntryHash());
		e3.setPurpose("P-REG:DENIED");
		central(genesis(1), e2, e3);

		assertThat(verifier.verifyAll().problems())
				.containsExactly(new AuditProblem(3L, "CENTRAL", AuditProblemType.CONTENT_CHANGED));
	}

	@Test
	void aRemovedEntryIsDetectedAndAnOutOfOrderOneIsNot() {
		AuditLogEntry e2 = entry(2, AuditChainVerifier.GENESIS_HASH);
		central(genesis(1), entry(3, e2.getEntryHash()));

		assertThat(verifier.verifyAll().problems())
				.containsExactly(new AuditProblem(3L, "CENTRAL", AuditProblemType.PREDECESSOR_MISSING));

		when(repository.existsByEntryHashAndVanIdIsNull(e2.getEntryHash())).thenReturn(true);
		assertThat(verifier.verifyAll().intact()).isTrue();
	}

	@Test
	void anEntryRewrittenWithANewHashBreaksTheNextLink() {
		AuditLogEntry e2 = entry(2, AuditChainVerifier.GENESIS_HASH);
		AuditLogEntry e3 = entry(3, e2.getEntryHash());
		e2.setStatus("DENIED");
		e2.setEntryHash(AuditLogServiceImpl.entryHash(e2.getPrevHash(), e2));
		central(genesis(1), e2, e3);

		assertThat(verifier.verifyAll().problems())
				.containsExactly(new AuditProblem(3L, "CENTRAL", AuditProblemType.PREDECESSOR_MISSING));
	}

	@Test
	void olderEntriesWhoseTimeTheDatabaseRoundedStillMatch() {
		AuditLogEntry truncated = entry(2, "p", Instant.parse("2026-10-29T10:00:00.123456Z"));
		truncated.setCreatedAt(Instant.parse("2026-10-29T10:00:00.123Z"));
		AuditLogEntry roundedUp = entry(3, "p", Instant.parse("2026-10-29T10:00:00.123500Z"));
		roundedUp.setCreatedAt(Instant.parse("2026-10-29T10:00:00.124Z"));
		AuditLogEntry exact = entry(4, "p", Instant.parse("2026-10-29T10:00:00.125Z"));

		assertThat(verifier.contentMatches(truncated)).isTrue();
		assertThat(verifier.contentMatches(roundedUp)).isTrue();
		assertThat(verifier.contentMatches(exact)).isTrue();

		exact.setStatus("DENIED");
		assertThat(verifier.contentMatches(exact)).isFalse();
		AuditLogEntry precise = entry(5, "p", Instant.parse("2026-10-29T10:00:00.123456Z"));
		precise.setStatus("DENIED");
		assertThat(verifier.contentMatches(precise)).isFalse();
	}

	@Test
	void olderEntriesHashedWithNanosecondsMatchUnlessEdited() {
		AuditLogEntry early = entry(2, "p", Instant.parse("2026-10-29T10:00:00.122500001Z"));
		early.setCreatedAt(Instant.parse("2026-10-29T10:00:00.123Z"));
		AuditLogEntry late = entry(3, "p", Instant.parse("2026-10-29T10:00:00.123999999Z"));
		late.setCreatedAt(Instant.parse("2026-10-29T10:00:00.123Z"));

		assertThat(verifier.contentMatches(early)).isTrue();
		assertThat(verifier.contentMatches(late)).isTrue();

		early.setStatus("DENIED");
		assertThat(verifier.contentMatches(early)).isFalse();
		late.setCreatedAt(Instant.parse("2026-10-29T10:00:00.126Z"));
		assertThat(verifier.contentMatches(late)).isFalse();
	}

	@Test
	void incompleteEntriesFail() {
		AuditLogEntry noTime = entry(2, "p");
		noTime.setCreatedAt(null);
		AuditLogEntry noPrev = entry(3, "p");
		noPrev.setPrevHash(null);
		AuditLogEntry noHash = entry(4, "p");
		noHash.setEntryHash(null);

		assertThat(List.of(noTime, noPrev, noHash)).noneMatch(verifier::contentMatches);
		assertThat(verifier.verifyEntries(List.of(noPrev)).problems()).extracting(AuditProblem::problem)
				.containsExactly(AuditProblemType.CONTENT_CHANGED, AuditProblemType.PREDECESSOR_MISSING);
	}

	@Test
	void aChangedGenesisRowIsDetected() {
		AuditLogEntry badHash = genesis(1);
		badHash.setEntryHash("x".repeat(64));
		AuditLogEntry badPrev = genesis(2);
		badPrev.setPrevHash("y".repeat(64));
		central(badHash, badPrev, genesis(3));

		assertThat(verifier.verifyAll().problems()).extracting(AuditProblem::entryId).containsExactly(1L, 2L);
	}

	@Test
	void longChainsAreReadPageByPage() {
		List<AuditLogEntry> first = new ArrayList<>();
		String prev = AuditChainVerifier.GENESIS_HASH;
		for (long id = 1; id <= AuditChainVerifier.PAGE_SIZE; id++) {
			AuditLogEntry e = entry(id, prev);
			first.add(e);
			prev = e.getEntryHash();
		}
		when(repository.findByVanIdIsNullAndIdGreaterThanOrderByIdAsc(eq(0L), any())).thenReturn(first);
		when(repository.findByVanIdIsNullAndIdGreaterThanOrderByIdAsc(eq((long) AuditChainVerifier.PAGE_SIZE),
				any())).thenReturn(List.of(entry(AuditChainVerifier.PAGE_SIZE + 1, prev)));

		AuditIntegrityReport report = verifier.verifyAll();

		assertThat(report.intact()).isTrue();
		assertThat(report.entriesChecked()).isEqualTo(AuditChainVerifier.PAGE_SIZE + 1);
	}

	@Test
	void theProblemListIsCapped() {
		List<AuditLogEntry> rows = new ArrayList<>();
		for (long id = 1; id <= AuditIntegrityReport.MAX_PROBLEMS + 1; id++) {
			AuditLogEntry e = entry(id, AuditChainVerifier.GENESIS_HASH);
			e.setStatus("DENIED");
			rows.add(e);
		}
		central(rows.toArray(AuditLogEntry[]::new));

		AuditIntegrityReport report = verifier.verifyAll();

		assertThat(report.intact()).isFalse();
		assertThat(report.problems()).hasSize(AuditIntegrityReport.MAX_PROBLEMS);
		assertThat(report.problemsTruncated()).isTrue();
	}

	@Test
	void aVanChecksItsOneChain() {
		SyncOrigin.use(new SyncProperties(7, 3, null, "", 200, 30000));
		AuditLogEntry e2 = entry(2, AuditChainVerifier.GENESIS_HASH);
		AuditLogEntry e3 = onVan(entry(3, e2.getEntryHash()), 7, null);
		when(repository.findByIdGreaterThanOrderByIdAsc(eq(0L), any())).thenReturn(List.of(genesis(1), e3));

		AuditIntegrityReport report = verifier.verifyAll();

		assertThat(report.chainsChecked()).isEqualTo(1);
		assertThat(report.problems())
				.containsExactly(new AuditProblem(3L, "LOCAL", AuditProblemType.PREDECESSOR_MISSING));
		when(repository.existsByEntryHash(e2.getEntryHash())).thenReturn(true);
		assertThat(verifier.verifyEntries(List.of(e3)).intact()).isTrue();
		verify(repository, never()).findUploadedVanIds();
	}

	@Test
	void selectedEntriesAreCheckedAgainstTheirOwnChain() {
		AuditLogEntry centralEntry = entry(2, "c".repeat(64));
		AuditLogEntry vanEntry = onVan(entry(3, "v".repeat(64)), 5, 9L);
		when(repository.existsByEntryHashAndVanIdIsNull("c".repeat(64))).thenReturn(true);

		AuditIntegrityReport report = verifier.verifyEntries(List.of(centralEntry, vanEntry));

		assertThat(report.chainsChecked()).isZero();
		assertThat(report.entriesChecked()).isEqualTo(2);
		assertThat(report.problems())
				.containsExactly(new AuditProblem(3L, "VAN:5", AuditProblemType.PREDECESSOR_MISSING));
		verify(repository).existsByEntryHashAndVanId("v".repeat(64), 5);
	}
}
