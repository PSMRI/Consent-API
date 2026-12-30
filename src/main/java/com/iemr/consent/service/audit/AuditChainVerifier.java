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

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongFunction;
import java.util.function.Predicate;
import java.util.function.ToLongFunction;
import java.util.stream.LongStream;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.iemr.consent.data.audit.AuditLogEntry;
import com.iemr.consent.model.audit.AuditIntegrityReport;
import com.iemr.consent.model.audit.AuditProblem;
import com.iemr.consent.model.audit.AuditProblemType;
import com.iemr.consent.repository.audit.AuditLogRepository;
import com.iemr.consent.service.sync.SyncOrigin;
import com.iemr.consent.utils.crypto.Sha256;

/**
<<<<<<< Updated upstream
 * The audit-log integrity check (feature 023). Each entry's hash is recomputed from its content and its
=======
 * The audit-log integrity check. Each entry's hash is recomputed from its content and its
>>>>>>> Stashed changes
 * {@code PrevHash} (CONTENT_CHANGED when it differs), and each entry must point back to an entry of its own chain
 * (PREDECESSOR_MISSING when none has that hash, so an earlier entry was removed or rewritten).
 *
 * <p>Chains follow {@link AuditLogServiceImpl}: a van has one chain; central has its own (no {@code VanID}) and one per
 * van whose entries it received, in the van's order. A {@code GENESIS} row starts a chain; central may also hold a
 * van's uploaded genesis row, so pointing back to the genesis hash is always accepted. Entries written before times
 * were cut to milliseconds were hashed with the clock's nanoseconds but stored with a rounded time; for those the
 * original time is searched within the rounding window (−0.5 ms to +1 ms), nanosecond by nanosecond. That is slow
 * for many entries, so each answer is remembered until the server restarts.</p>
 */
@Service
public class AuditChainVerifier {

	static final String GENESIS = "GENESIS";

	static final String GENESIS_HASH = Sha256.hex(GENESIS);

	static final String NO_HASH = "0".repeat(64);

	static final String CENTRAL = "CENTRAL";

	static final String LOCAL = "LOCAL";

	static final int PAGE_SIZE = 1000;

	private static final long ROUNDED_FROM_MICROS = -500;

	private static final long ROUNDED_TO_MICROS = 999;

	private static final int NANOS_PER_MICRO = 1000;

	private static final Pageable PAGE = PageRequest.of(0, PAGE_SIZE);

	private final AuditLogRepository repository;

	private final Clock clock;

	/** Whether a rounded time explains the mismatch, by stored hash and hash of the present content. */
	private final Map<String, Boolean> roundedTimeAnswers = new ConcurrentHashMap<>();

	public AuditChainVerifier(AuditLogRepository repository, Clock clock) {
		this.repository = repository;
		this.clock = clock;
	}

	/** Walks every chain on this server. */
	public AuditIntegrityReport verifyAll() {
		Findings findings = new Findings();
		int chains = 1;
		if (SyncOrigin.current().isVan()) {
			walk(findings, LOCAL, after -> repository.findByIdGreaterThanOrderByIdAsc(after, PAGE),
					AuditLogEntry::getId, repository::existsByEntryHash);
		} else {
			walk(findings, CENTRAL, after -> repository.findByVanIdIsNullAndIdGreaterThanOrderByIdAsc(after, PAGE),
					AuditLogEntry::getId, repository::existsByEntryHashAndVanIdIsNull);
			for (Integer vanId : repository.findUploadedVanIds()) {
				walk(findings, van(vanId), after -> repository.findVanChainPage(vanId, after, PAGE),
						AuditChainVerifier::vanOrder, hash -> repository.existsByEntryHashAndVanId(hash, vanId));
				chains++;
			}
		}
		return findings.report(chains);
	}

	/** Checks the given entries only (the DPO export): each one's content and that its predecessor exists. */
	public AuditIntegrityReport verifyEntries(Collection<AuditLogEntry> entries) {
		Findings findings = new Findings();
		for (AuditLogEntry entry : entries) {
			findings.check(entry, chainOf(entry), null, existsIn(entry));
		}
		return findings.report(0);
	}

	private static void walk(Findings findings, String chain, LongFunction<List<AuditLogEntry>> pageAfter,
			ToLongFunction<AuditLogEntry> order, Predicate<String> exists) {
		long after = 0;
		String previous = null;
		List<AuditLogEntry> rows;
		do {
			rows = pageAfter.apply(after);
			for (AuditLogEntry entry : rows) {
				findings.check(entry, chain, previous, exists);
				previous = entry.getEntryHash();
				after = order.applyAsLong(entry);
			}
		} while (rows.size() == PAGE_SIZE);
	}

	private static long vanOrder(AuditLogEntry entry) {
		return entry.getVanSerialNo() != null ? entry.getVanSerialNo() : entry.getId();
	}

	private static String van(Integer vanId) {
		return "VAN:" + vanId;
	}

	private static String chainOf(AuditLogEntry entry) {
		if (SyncOrigin.current().isVan()) {
			return LOCAL;
		}
		return entry.getVanId() == null ? CENTRAL : van(entry.getVanId());
	}

	private Predicate<String> existsIn(AuditLogEntry entry) {
		if (SyncOrigin.current().isVan()) {
			return repository::existsByEntryHash;
		}
		Integer vanId = entry.getVanId();
		return vanId == null ? repository::existsByEntryHashAndVanIdIsNull
				: hash -> repository.existsByEntryHashAndVanId(hash, vanId);
	}

	/** Whether the entry's content still gives its stored hash. */
	boolean contentMatches(AuditLogEntry entry) {
		Instant createdAt = entry.getCreatedAt();
		if (createdAt == null || entry.getPrevHash() == null || entry.getEntryHash() == null) {
			return false;
		}
		String presentHash = AuditLogServiceImpl.entryHash(entry.getPrevHash(), entry, createdAt);
		if (entry.getEntryHash().equals(presentHash)) {
			return true;
		}
		if (createdAt.getNano() % 1_000_000 != 0) {
			return false;
		}
		return roundedTimeAnswers.computeIfAbsent(entry.getEntryHash() + presentHash, key -> matchesARoundedTime(entry));
	}

	/** Tries every time the database would have stored as this entry's {@code CreatedAt}. */
	private static boolean matchesARoundedTime(AuditLogEntry entry) {
		byte[] expected;
		try {
			expected = HexFormat.of().parseHex(entry.getEntryHash());
		} catch (IllegalArgumentException e) {
			return false;
		}
		MessageDigest beforeTime = sha256();
		beforeTime.update((entry.getPrevHash() + AuditLogServiceImpl.contentBeforeTime(entry))
				.getBytes(StandardCharsets.UTF_8));
		return LongStream.rangeClosed(ROUNDED_FROM_MICROS, ROUNDED_TO_MICROS).parallel()
				.anyMatch(micros -> matchesWithinMicro(beforeTime, expected,
						entry.getCreatedAt().plusNanos(micros * NANOS_PER_MICRO)));
	}

	/** The whole microsecond first, then its other 999 nanoseconds, which differ only in the last three digits. */
	private static boolean matchesWithinMicro(MessageDigest beforeTime, byte[] expected, Instant micro) {
		if (Arrays.equals(expected, copyOf(beforeTime).digest(micro.toString().getBytes(StandardCharsets.UTF_8)))) {
			return true;
		}
		byte[] time = micro.plusNanos(1).toString().getBytes(StandardCharsets.UTF_8);
		int lastDigit = time.length - 2;
		for (int nanos = 1; nanos < NANOS_PER_MICRO; nanos++) {
			time[lastDigit] = (byte) ('0' + nanos % 10);
			time[lastDigit - 1] = (byte) ('0' + nanos / 10 % 10);
			time[lastDigit - 2] = (byte) ('0' + nanos / 100);
			if (Arrays.equals(expected, copyOf(beforeTime).digest(time))) {
				return true;
			}
		}
		return false;
	}

	private static MessageDigest sha256() {
		try {
			return MessageDigest.getInstance("SHA-256");
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("SHA-256 is not available", e);
		}
	}

	/** The digest with the unchanging content already read, so only the time is hashed for each try. */
	private static MessageDigest copyOf(MessageDigest digest) {
		try {
			return (MessageDigest) digest.clone();
		} catch (CloneNotSupportedException e) {
			throw new IllegalStateException("SHA-256 cannot be copied", e);
		}
	}

	/** Problems found so far, capped. */
	private final class Findings {

		private final List<AuditProblem> problems = new ArrayList<>();

		private long checked;

		private boolean truncated;

		void check(AuditLogEntry entry, String chain, String previous, Predicate<String> exists) {
			checked++;
			if (GENESIS.equals(entry.getAction())) {
				if (!NO_HASH.equals(entry.getPrevHash()) || !GENESIS_HASH.equals(entry.getEntryHash())) {
					add(entry, chain, AuditProblemType.CONTENT_CHANGED);
				}
				return;
			}
			if (!contentMatches(entry)) {
				add(entry, chain, AuditProblemType.CONTENT_CHANGED);
			}
			String prevHash = entry.getPrevHash();
			boolean linked = prevHash != null && (prevHash.equals(previous) || GENESIS_HASH.equals(prevHash)
					|| exists.test(prevHash));
			if (!linked) {
				add(entry, chain, AuditProblemType.PREDECESSOR_MISSING);
			}
		}

		private void add(AuditLogEntry entry, String chain, AuditProblemType type) {
			if (problems.size() < AuditIntegrityReport.MAX_PROBLEMS) {
				problems.add(new AuditProblem(entry.getId(), chain, type));
			} else {
				truncated = true;
			}
		}

		AuditIntegrityReport report(int chains) {
			return new AuditIntegrityReport(problems.isEmpty(), checked, chains, clock.instant(),
					List.copyOf(problems), truncated);
		}
	}
}
