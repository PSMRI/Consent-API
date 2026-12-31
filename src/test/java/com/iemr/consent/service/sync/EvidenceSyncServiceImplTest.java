/*
 * AMRIT – Accessible Medical Records via Integrated Technologies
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

package com.iemr.consent.service.sync;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.PlatformTransactionManager;

import com.iemr.consent.config.SyncProperties;
import com.iemr.consent.data.evidence.ConsentEvidence;
import com.iemr.consent.data.evidence.EvidenceType;
import com.iemr.consent.model.sync.EvidencePushResult;
import com.iemr.consent.repository.evidence.ConsentEvidenceRepository;
import com.iemr.consent.service.evidence.EvidenceStorage;
import com.iemr.consent.support.TestFixtures;
import com.iemr.consent.utils.crypto.Sha256;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;

/** Evidence file sync: central receive and van push (feature 011). */
class EvidenceSyncServiceImplTest {

	private static final String ID = "0f8fad5b-d9cb-469f-a165-70867728950e";

	private static final byte[] FILE = "voice".getBytes();

	private static final String SHA = Sha256.hex(FILE);

	private static final String KEY = "central-session-key";

	private ConsentEvidenceRepository repository;

	private EvidenceStorage storage;

	private CentralEvidenceClient central;

	private EvidenceSyncServiceImpl service;

	@BeforeEach
	void setUp() {
		repository = mock(ConsentEvidenceRepository.class);
		storage = mock(EvidenceStorage.class);
		central = mock(CentralEvidenceClient.class);
		service = new EvidenceSyncServiceImpl(repository, storage, central, mock(PlatformTransactionManager.class),
				TestFixtures.CLOCK);
	}

	@AfterEach
	void central() {
		SyncOrigin.use(null);
	}

	private static ConsentEvidence evidence(EvidenceType type, String fileRef) {
		ConsentEvidence e = new ConsentEvidence();
		e.setEvidenceId(ID);
		e.setType(type);
		e.setSha256(SHA);
		e.setFileRef(fileRef);
		return e;
	}

	@Test
	void centralStoresAMatchingFileOnce() {
		when(repository.findById(ID)).thenReturn(Optional.of(evidence(EvidenceType.VOICE_CLIP, null)));
		when(storage.store(ID, FILE)).thenReturn("ref-1");
		when(repository.attachFile(ID, "ref-1")).thenReturn(1);

		assertThat(service.receive(ID.toUpperCase(), SHA, FILE).alreadyReceived()).isFalse();
		verify(storage, never()).delete(anyString());
	}

	@Test
	void aFileAlreadyThereIsNotStoredAgain() {
		when(repository.findById(ID)).thenReturn(Optional.of(evidence(EvidenceType.SIGNED_FORM_PHOTO, "ref-0")));

		assertThat(service.receive(ID, SHA, FILE)).satisfies(r -> {
			assertThat(r.evidenceId()).isEqualTo(ID);
			assertThat(r.alreadyReceived()).isTrue();
		});
		verify(storage, never()).store(any(), any());
	}

	@Test
	void aConcurrentPushKeepsTheFirstFile() {
		when(repository.findById(ID)).thenReturn(Optional.of(evidence(EvidenceType.VOICE_CLIP, null)));
		when(storage.store(ID, FILE)).thenReturn("ref-2");
		when(repository.attachFile(ID, "ref-2")).thenReturn(0);

		assertThat(service.receive(ID, SHA, FILE).alreadyReceived()).isTrue();
		verify(storage).delete("ref-2");
	}

	@Test
	void unknownIdsAndNonFileEvidenceAreNotFound() {
		assertError(() -> service.receive("not-a-uuid", SHA, FILE), ErrorCode.NOT_FOUND);
		assertError(() -> service.receive(null, SHA, FILE), ErrorCode.NOT_FOUND);
		when(repository.findById(ID)).thenReturn(Optional.empty());
		assertError(() -> service.receive(ID, SHA, FILE), ErrorCode.NOT_FOUND);
		when(repository.findById(ID)).thenReturn(Optional.of(evidence(EvidenceType.WITNESS, null)));
		assertError(() -> service.receive(ID, SHA, FILE), ErrorCode.NOT_FOUND);
		when(repository.findById(ID)).thenReturn(Optional.of(evidence(null, null)));
		assertError(() -> service.receive(ID, SHA, FILE), ErrorCode.NOT_FOUND);
		ConsentEvidence deleted = evidence(EvidenceType.VOICE_CLIP, null);
		deleted.setDeleted(true);
		when(repository.findById(ID)).thenReturn(Optional.of(deleted));
		assertError(() -> service.receive(ID, SHA, FILE), ErrorCode.NOT_FOUND);
	}

	@Test
	void hashesMustMatchTheRow() {
		when(repository.findById(ID)).thenReturn(Optional.of(evidence(EvidenceType.VOICE_CLIP, null)));

		assertError(() -> service.receive(ID, "a".repeat(64), FILE), ErrorCode.EVIDENCE_HASH_MISMATCH);
		assertError(() -> service.receive(ID, SHA, "other".getBytes()), ErrorCode.EVIDENCE_HASH_MISMATCH);
		verify(storage, never()).store(any(), any());
	}

	@Test
	void pushNeedsAVanWithACentralUrl() {
		assertError(() -> service.push(KEY), ErrorCode.STATE_CONFLICT);
		SyncOrigin.use(new SyncProperties(3, null, null, "", 200, 30000));
		assertError(() -> service.push(KEY), ErrorCode.STATE_CONFLICT);
	}

	@Test
	void vanPushesEachPendingFileAndRecordsTheOutcome() {
		SyncOrigin.use(new SyncProperties(3, 1, null, "https://central/consentapi", 20, 30000));
		String failing = "11111111-1111-1111-1111-111111111111";
		String unreadable = "22222222-2222-2222-2222-222222222222";
		String vanished = "33333333-3333-3333-3333-333333333333";
		String noFile = "44444444-4444-4444-4444-444444444444";
		when(repository.findPushCandidates(PageRequest.of(0, 20)))
				.thenReturn(List.of(ID, failing, unreadable, vanished, noFile));
		when(repository.findById(ID)).thenReturn(Optional.of(evidence(EvidenceType.VOICE_CLIP, "ref-ok")));
		ConsentEvidence bad = evidence(EvidenceType.VOICE_CLIP, "ref-bad");
		bad.setEvidenceId(failing);
		when(repository.findById(failing)).thenReturn(Optional.of(bad));
		ConsentEvidence gone = evidence(EvidenceType.VOICE_CLIP, "ref-gone");
		gone.setEvidenceId(unreadable);
		when(repository.findById(unreadable)).thenReturn(Optional.of(gone));
		when(repository.findById(vanished)).thenReturn(Optional.empty());
		when(repository.findById(noFile)).thenReturn(Optional.of(evidence(EvidenceType.VOICE_CLIP, null)));
		when(storage.read("ref-ok", SHA)).thenReturn(FILE);
		when(storage.read("ref-bad", SHA)).thenReturn(FILE);
		when(storage.read("ref-gone", SHA)).thenThrow(new IllegalStateException("missing"));
		when(central.push(ID, SHA, FILE, KEY)).thenReturn(null);
		when(central.push(failing, SHA, FILE, KEY)).thenReturn("EVIDENCE_HASH_MISMATCH");
		when(repository.countPushPending()).thenReturn(4L);

		EvidencePushResult result = service.push(KEY);

		assertThat(result).isEqualTo(new EvidencePushResult(1, 4, 4));
		verify(repository).markPushed(ID, TestFixtures.NOW);
		verify(repository).markPushFailed(failing, "EVIDENCE_HASH_MISMATCH");
		verify(repository).markPushFailed(unreadable, EvidenceSyncServiceImpl.LOCAL_FILE_UNREADABLE);
		verify(repository, never()).markPushed(eq(failing), any());
	}

	private static void assertError(org.assertj.core.api.ThrowableAssert.ThrowingCallable call, ErrorCode code) {
		assertThatThrownBy(call).isInstanceOf(ConsentApiException.class)
				.extracting(e -> ((ConsentApiException) e).getErrorCode()).isEqualTo(code);
	}
}
