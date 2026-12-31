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

package com.iemr.consent.service.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.iemr.consent.data.AuditColumns;
import com.iemr.consent.data.audit.AuditLogEntry;
import com.iemr.consent.config.SyncProperties;
import com.iemr.consent.repository.audit.AuditLogRepository;
import com.iemr.consent.service.sync.SyncOrigin;
import com.iemr.consent.support.TestFixtures;
import com.iemr.consent.utils.crypto.Sha256;

class AuditLogServiceImplTest {

	private final AuditLogRepository repository = mock(AuditLogRepository.class);

	private final AuditLogServiceImpl service = new AuditLogServiceImpl(repository, TestFixtures.CLOCK);

	@Test
	void newEntryChainsToTheLockedLastEntry() {
		AuditLogEntry last = new AuditLogEntry();
		last.setEntryHash("a".repeat(64));
		when(repository.findTopByVanIdIsNullOrderByIdDesc()).thenReturn(Optional.of(last));

		service.append(AuditLogService.CONSENT_CAPTURED, "c-1", 42L, "P-REG:GRANTED", "GRANTED", 7L, "10.0.0.1");

		ArgumentCaptor<AuditLogEntry> saved = ArgumentCaptor.forClass(AuditLogEntry.class);
		verify(repository).save(saved.capture());
		AuditLogEntry entry = saved.getValue();
		assertThat(entry.getPrevHash()).isEqualTo("a".repeat(64));
		assertThat(entry.getCreatedAt()).isEqualTo(TestFixtures.NOW);
		assertThat(entry.getEntryHash()).isEqualTo(Sha256.hex("a".repeat(64)
				+ "CONSENT_CAPTURED|c-1|42|P-REG:GRANTED|GRANTED|7|10.0.0.1|2026-10-29T10:00:00Z"));
	}

	@Test
	void nullFieldsHashAsEmpty() {
		AuditLogEntry entry = new AuditLogEntry();
		entry.setAction("X");
		entry.setCreatedAt(TestFixtures.NOW);

		assertThat(AuditLogServiceImpl.entryHash("p", entry))
				.isEqualTo(Sha256.hex("pX|||||||2026-10-29T10:00:00Z"));
	}

	@Test
	void entryHashIsUnchanged() {
		AuditLogEntry entry = new AuditLogEntry();
		entry.setAction(AuditLogService.CONSENT_CAPTURED);
		entry.setConsentId("c-1");
		entry.setBeneficiaryRegId(101L);
		entry.setPurpose("P-REG:GRANT");
		entry.setStatus("GRANTED");
		entry.setInitiator(7L);
		entry.setSourceIp("10.0.0.1");
		entry.setCreatedAt(Instant.parse("2026-11-16T10:00:00Z"));
		entry.setCreatedBy("someone-else");
		entry.setModifiedBy("ignored");

		assertThat(AuditLogServiceImpl.entryHash("0".repeat(64), entry))
				.as("golden value from before the standard columns were added; they are not hashed")
				.isEqualTo("bd84464a852bac9cb6e4f6bd239e125d4799337206246b83c384340c23d53081");
	}

	@Test
	void createdByIsTheInitiatorOrTheSystemUser() {
		AuditLogEntry last = new AuditLogEntry();
		last.setEntryHash("a".repeat(64));
		when(repository.findTopByVanIdIsNullOrderByIdDesc()).thenReturn(Optional.of(last));

		service.append("X", null, null, null, null, 7L, null);
		service.append("Y", null, null, null, null, null, null);

		ArgumentCaptor<AuditLogEntry> saved = ArgumentCaptor.forClass(AuditLogEntry.class);
		verify(repository, org.mockito.Mockito.times(2)).save(saved.capture());
		assertThat(saved.getAllValues()).extracting(AuditLogEntry::getCreatedBy)
				.containsExactly("7", AuditColumns.SYSTEM_USER);
		assertThat(saved.getAllValues()).noneMatch(AuditLogEntry::isDeleted);
	}

	@Test
	void missingGenesisRowFails() {
		when(repository.findTopByVanIdIsNullOrderByIdDesc()).thenReturn(Optional.empty());

		assertThatIllegalStateException().isThrownBy(() -> service.append("X", null, null, null, null, 1L, null));
		verify(repository, never()).save(org.mockito.ArgumentMatchers.any());
	}

	@Test
	void centralChainsOnlyToItsOwnEntries() {
		AuditLogEntry centralLast = new AuditLogEntry();
		centralLast.setEntryHash("c".repeat(64));
		when(repository.findTopByVanIdIsNullOrderByIdDesc()).thenReturn(Optional.of(centralLast));

		service.append("X", null, null, null, null, 1L, null);

		ArgumentCaptor<AuditLogEntry> saved = ArgumentCaptor.forClass(AuditLogEntry.class);
		verify(repository).save(saved.capture());
		assertThat(saved.getValue().getPrevHash()).isEqualTo("c".repeat(64));
		verify(repository, never()).findTopByOrderByIdDesc();
	}

	@Test
	void vanChainsToItsNewestEntry() {
		SyncOrigin.use(new SyncProperties(7, 3, null, "", 200, 30000));
		try {
			AuditLogEntry vanLast = new AuditLogEntry();
			vanLast.setEntryHash("v".repeat(64));
			when(repository.findTopByOrderByIdDesc()).thenReturn(Optional.of(vanLast));

			service.append("X", null, null, null, null, 1L, null);

			ArgumentCaptor<AuditLogEntry> saved = ArgumentCaptor.forClass(AuditLogEntry.class);
			verify(repository).save(saved.capture());
			assertThat(saved.getValue().getPrevHash()).isEqualTo("v".repeat(64));
			verify(repository, never()).findTopByVanIdIsNullOrderByIdDesc();
		} finally {
			SyncOrigin.use(null);
		}
	}

	@Test
	void timesAreCutToMillisecondsBeforeHashingSoTheStoredRowGivesTheSameHash() {
		AuditLogEntry last = new AuditLogEntry();
		last.setEntryHash("a".repeat(64));
		when(repository.findTopByVanIdIsNullOrderByIdDesc()).thenReturn(Optional.of(last));
		AuditLogServiceImpl precise = new AuditLogServiceImpl(repository,
				Clock.fixed(Instant.parse("2026-10-29T10:00:00.123456789Z"), ZoneOffset.UTC));

		precise.append("X", null, null, null, null, 1L, null);

		ArgumentCaptor<AuditLogEntry> saved = ArgumentCaptor.forClass(AuditLogEntry.class);
		verify(repository).save(saved.capture());
		assertThat(saved.getValue().getCreatedAt()).isEqualTo(Instant.parse("2026-10-29T10:00:00.123Z"));
		assertThat(saved.getValue().getEntryHash()).isEqualTo(AuditLogServiceImpl.entryHash("a".repeat(64),
				saved.getValue()));
	}
}
