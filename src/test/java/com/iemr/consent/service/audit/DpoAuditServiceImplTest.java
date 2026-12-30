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
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.iemr.consent.data.audit.AuditLogEntry;
import com.iemr.consent.data.consent.ConsentMode;
import com.iemr.consent.data.consent.ConsentingParty;
import com.iemr.consent.data.consent.EventType;
import com.iemr.consent.data.consent.SyncStatus;
import com.iemr.consent.data.evidence.ConsentEvidence;
import com.iemr.consent.data.evidence.EvidenceType;
import com.iemr.consent.model.audit.AuditIntegrityReport;
import com.iemr.consent.model.audit.DpoExport;
import com.iemr.consent.model.audit.ExportReason;
import com.iemr.consent.model.principal.ConsentEventView;
import com.iemr.consent.model.principal.PatientConsents;
import com.iemr.consent.repository.audit.AuditLogRepository;
import com.iemr.consent.repository.evidence.ConsentEvidenceRepository;
import com.iemr.consent.service.principal.PrincipalConsentService;
import com.iemr.consent.support.ConsentFixtures;
import com.iemr.consent.support.TestFixtures;

class DpoAuditServiceImplTest {

	private final AuditChainVerifier verifier = mock(AuditChainVerifier.class);

	private final PrincipalConsentService consents = mock(PrincipalConsentService.class);

	private final ConsentEvidenceRepository evidence = mock(ConsentEvidenceRepository.class);

	private final AuditLogRepository auditRepository = mock(AuditLogRepository.class);

	private final AuditLogService audit = mock(AuditLogService.class);

	private final DpoAuditServiceImpl service = new DpoAuditServiceImpl(verifier, consents, evidence,
			auditRepository, audit, TestFixtures.CLOCK);

	private static final AuditIntegrityReport INTACT = new AuditIntegrityReport(true, 1, 0, TestFixtures.NOW,
			List.of(), false);

	@Test
	void theIntegrityCheckWalksEveryChain() {
		when(verifier.verifyAll()).thenReturn(INTACT);

		assertThat(service.verifyAuditLog()).isSameAs(INTACT);
	}

	@Test
	void exportHoldsHistoryProofsEntriesAndTheirCheckAndIsAudited() {
		ConsentEventView event = new ConsentEventView("26122900001", EventType.NEW, ConsentingParty.SELF, 11L, "en",
				ConsentMode.SIGNATURE_PHOTO, 42L, TestFixtures.NOW, 7, "MMU", "d-1", SyncStatus.SYNCED, List.of(),
				null, null);
		PatientConsents patient = new PatientConsents(List.of(), List.of(event));
		when(consents.consents(1001L)).thenReturn(patient);
		ConsentEvidence proof = new ConsentEvidence();
		proof.setEvidenceId("e-1");
		proof.setConsentId("26122900001");
		proof.setType(EvidenceType.SIGNED_FORM_PHOTO);
		proof.setSha256("f".repeat(64));
		proof.setContentType("image/jpeg");
		proof.setSizeBytes(2048L);
		proof.setDurationSec(BigDecimal.ONE);
		proof.setWitnessNameEncrypted("CIPHER-TEXT");
		proof.setCreatedAt(TestFixtures.NOW);
		when(evidence.findByConsentIdInAndDeletedFalseOrderByCreatedAtAsc(List.of("26122900001")))
				.thenReturn(List.of(proof));
		AuditLogEntry entry = new AuditLogEntry();
		entry.setId(9L);
		entry.setAction(AuditLogService.CONSENT_CAPTURED);
		entry.setConsentId("26122900001");
		entry.setVanId(5);
		entry.setPrevHash("a".repeat(64));
		entry.setEntryHash("b".repeat(64));
		entry.setCreatedAt(TestFixtures.NOW);
		when(auditRepository.findByBeneficiaryRegIdOrderByIdAsc(1001L)).thenReturn(List.of(entry));
		when(verifier.verifyEntries(List.of(entry))).thenReturn(INTACT);

		DpoExport export = service.export(1001L, ExportReason.COMPLAINT, ConsentFixtures.WORKER, "10.0.0.1");

		assertThat(export.beneficiaryRegId()).isEqualTo(1001L);
		assertThat(export.generatedAt()).isEqualTo(TestFixtures.NOW);
		assertThat(export.generatedBy()).isEqualTo(42L);
		assertThat(export.consents()).isSameAs(patient);
		assertThat(export.proofs()).singleElement().satisfies(p -> {
			assertThat(p.evidenceId()).isEqualTo("e-1");
			assertThat(p.type()).isEqualTo(EvidenceType.SIGNED_FORM_PHOTO);
			assertThat(p.sha256()).isEqualTo("f".repeat(64));
			assertThat(p.sizeBytes()).isEqualTo(2048L);
			assertThat(p.toString()).doesNotContain("CIPHER-TEXT");
		});
		assertThat(export.auditEntries()).singleElement().satisfies(a -> {
			assertThat(a.id()).isEqualTo(9L);
			assertThat(a.vanId()).isEqualTo(5);
			assertThat(a.entryHash()).isEqualTo("b".repeat(64));
		});
		assertThat(export.integrity()).isSameAs(INTACT);
		verify(audit).append(AuditLogService.DPO_EXPORTED, null, 1001L,
				"reason:COMPLAINT;consents:1;proofs:1;entries:1;intact:true", DpoAuditServiceImpl.EXPORTED, 42L, "10.0.0.1");
	}

	@Test
	void aPatientWithoutConsentsStillGetsTheirAuditEntries() {
		when(consents.consents(1001L)).thenReturn(new PatientConsents(List.of(), List.of()));
		when(verifier.verifyEntries(any())).thenReturn(INTACT);

		DpoExport export = service.export(1001L, ExportReason.AUDIT, ConsentFixtures.WORKER, null);

		assertThat(export.proofs()).isEmpty();
		assertThat(export.auditEntries()).isEmpty();
		verify(evidence, never()).findByConsentIdInAndDeletedFalseOrderByCreatedAtAsc(anyCollection());
	}
}
