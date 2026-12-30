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

import java.time.Clock;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.iemr.consent.data.audit.AuditLogEntry;
import com.iemr.consent.data.evidence.ConsentEvidence;
import com.iemr.consent.model.audit.AuditIntegrityReport;
import com.iemr.consent.model.audit.DpoExport;
import com.iemr.consent.model.audit.ExportReason;
import com.iemr.consent.model.principal.ConsentEventView;
import com.iemr.consent.model.principal.PatientConsents;
import com.iemr.consent.repository.audit.AuditLogRepository;
import com.iemr.consent.repository.evidence.ConsentEvidenceRepository;
import com.iemr.consent.service.principal.PrincipalConsentService;
import com.iemr.consent.utils.auth.AuthenticatedUser;

/**
<<<<<<< Updated upstream
 * Feature 023. The export reads the patient's consents the same way as API 8, the proof rows of those consent events
=======
 * The export reads the patient's consents the same way as the consents view, the proof rows of those consent events
>>>>>>> Stashed changes
 * (no files, no witness names) and every audit entry about the patient, checks those entries and records the export
 * and its reason as {@code DPO_EXPORTED}, in one transaction.
 */
@Service
public class DpoAuditServiceImpl implements DpoAuditService {

	static final String EXPORTED = "EXPORTED";

	private final AuditChainVerifier verifier;

	private final PrincipalConsentService consentService;

	private final ConsentEvidenceRepository evidenceRepository;

	private final AuditLogRepository auditRepository;

	private final AuditLogService audit;

	private final Clock clock;

	public DpoAuditServiceImpl(AuditChainVerifier verifier, PrincipalConsentService consentService,
			ConsentEvidenceRepository evidenceRepository, AuditLogRepository auditRepository, AuditLogService audit,
			Clock clock) {
		this.verifier = verifier;
		this.consentService = consentService;
		this.evidenceRepository = evidenceRepository;
		this.auditRepository = auditRepository;
		this.audit = audit;
		this.clock = clock;
	}

	@Override
	@Transactional(readOnly = true)
	public AuditIntegrityReport verifyAuditLog() {
		return verifier.verifyAll();
	}

	@Override
	@Transactional
	public DpoExport export(Long benRegId, ExportReason reason, AuthenticatedUser user, String sourceIp) {
		PatientConsents consents = consentService.consents(benRegId);
		List<String> consentIds = consents.history().stream().map(ConsentEventView::consentId).toList();
		List<DpoExport.Proof> proofs = consentIds.isEmpty() ? List.of()
				: evidenceRepository.findByConsentIdInAndDeletedFalseOrderByCreatedAtAsc(consentIds).stream()
						.map(DpoAuditServiceImpl::proof).toList();
		List<AuditLogEntry> entries = auditRepository.findByBeneficiaryRegIdOrderByIdAsc(benRegId);
		AuditIntegrityReport integrity = verifier.verifyEntries(entries);
		audit.append(AuditLogService.DPO_EXPORTED, null, benRegId, "reason:" + reason + ";consents:" + consentIds.size()
				+ ";proofs:" + proofs.size() + ";entries:" + entries.size() + ";intact:" + integrity.intact(), EXPORTED,
				user.userId(), sourceIp);
		return new DpoExport(benRegId, clock.instant(), user.userId(), consents, proofs,
				entries.stream().map(DpoAuditServiceImpl::entry).toList(), integrity);
	}

	private static DpoExport.Proof proof(ConsentEvidence e) {
		return new DpoExport.Proof(e.getEvidenceId(), e.getConsentId(), e.getType(), e.getSha256(),
				e.getContentType(), e.getSizeBytes(), e.getDurationSec(), e.getOtpStatus(), e.getMaskedPhone(),
				e.getWitnessRelationship(), e.getAudioType(), e.getPlaybackStartedAt(), e.getPlaybackEndedAt(),
				e.getPlayedToEnd(), e.getCreatedAt());
	}

	private static DpoExport.AuditEntry entry(AuditLogEntry e) {
		return new DpoExport.AuditEntry(e.getId(), e.getAction(), e.getConsentId(), e.getPurpose(), e.getStatus(),
				e.getInitiator(), e.getSourceIp(), e.getCreatedAt(), e.getVanId(), e.getPrevHash(), e.getEntryHash());
	}
}
