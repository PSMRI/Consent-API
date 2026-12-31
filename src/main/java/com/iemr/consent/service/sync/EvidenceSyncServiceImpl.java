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

import java.time.Clock;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.iemr.consent.config.SyncProperties;
import com.iemr.consent.data.evidence.ConsentEvidence;
import com.iemr.consent.model.sync.EvidencePushResult;
import com.iemr.consent.model.sync.EvidenceReceiveResult;
import com.iemr.consent.repository.evidence.ConsentEvidenceRepository;
import com.iemr.consent.service.evidence.EvidenceStorage;
import com.iemr.consent.utils.crypto.Sha256;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;

/**
 * Evidence file sync (feature 011). Central stores a pushed file only for a known file evidence row and only when
 * the file matches the row's SHA-256; a repeated push changes nothing. A van pushes one file at a time, each in its
 * own transaction, so one failure never stops the others. Only counts and exception class names are logged.
 */
@Service
public class EvidenceSyncServiceImpl implements EvidenceSyncService {

	private static final Logger LOGGER = LoggerFactory.getLogger(EvidenceSyncServiceImpl.class);

	/** Failure reason when the van's own copy cannot be read back (missing, or no longer matching its hash). */
	static final String LOCAL_FILE_UNREADABLE = "LOCAL_FILE_UNREADABLE";

	private final ConsentEvidenceRepository repository;

	private final EvidenceStorage storage;

	private final CentralEvidenceClient central;

	private final TransactionTemplate transaction;

	private final Clock clock;

	public EvidenceSyncServiceImpl(ConsentEvidenceRepository repository, EvidenceStorage storage,
			CentralEvidenceClient central, PlatformTransactionManager transactionManager, Clock clock) {
		this.repository = repository;
		this.storage = storage;
		this.central = central;
		this.transaction = new TransactionTemplate(transactionManager);
		this.clock = clock;
	}

	@Override
	public EvidenceReceiveResult receive(String evidenceId, String sha256, byte[] content) {
		String id = uuid(evidenceId);
		ConsentEvidence evidence = repository.findById(id)
				.filter(e -> e.getType() != null && e.getType().isFile() && !e.isDeleted())
				.orElseThrow(() -> new ConsentApiException(ErrorCode.NOT_FOUND));
		if (!evidence.getSha256().equals(sha256) || !evidence.getSha256().equals(Sha256.hex(content))) {
			throw new ConsentApiException(ErrorCode.EVIDENCE_HASH_MISMATCH);
		}
		if (evidence.getFileRef() != null) {
			return new EvidenceReceiveResult(id, true);
		}
		String fileRef = storage.store(id, content);
		Integer attached = transaction.execute(status -> repository.attachFile(id, fileRef));
		if (attached == null || attached != 1) {
			storage.delete(fileRef);
			return new EvidenceReceiveResult(id, true);
		}
		return new EvidenceReceiveResult(id, false);
	}

	@Override
	public EvidencePushResult push(String serverAuthorization) {
		SyncProperties origin = SyncOrigin.current();
		if (!origin.canPush()) {
			throw new ConsentApiException(ErrorCode.STATE_CONFLICT);
		}
		List<String> candidates = repository.findPushCandidates(PageRequest.of(0, origin.pushBatchSize()));
		int pushed = 0;
		int failed = 0;
		for (String id : candidates) {
			if (pushOne(id, serverAuthorization)) {
				pushed++;
			} else {
				failed++;
			}
		}
		long pending = repository.countPushPending();
		LOGGER.info("Evidence push: {} pushed, {} failed, {} pending", pushed, failed, pending);
		return new EvidencePushResult(pushed, failed, pending);
	}

	private boolean pushOne(String id, String serverAuthorization) {
		ConsentEvidence evidence = repository.findById(id).orElse(null);
		if (evidence == null || evidence.getFileRef() == null) {
			return false;
		}
		String reason;
		try {
			byte[] content = storage.read(evidence.getFileRef(), evidence.getSha256());
			reason = central.push(id, evidence.getSha256(), content, serverAuthorization);
		} catch (RuntimeException e) {
			LOGGER.warn("Evidence file could not be read for push ({})", e.getClass().getSimpleName());
			reason = LOCAL_FILE_UNREADABLE;
		}
		String failure = reason;
		transaction.executeWithoutResult(status -> {
			if (failure == null) {
				repository.markPushed(id, clock.instant());
			} else {
				repository.markPushFailed(id, failure);
			}
		});
		return failure == null;
	}

	/** Evidence ids are UUIDs; anything else cannot exist. */
	private static String uuid(String id) {
		try {
			return UUID.fromString(id).toString();
		} catch (IllegalArgumentException | NullPointerException e) {
			throw new ConsentApiException(ErrorCode.NOT_FOUND);
		}
	}
}
