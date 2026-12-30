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

package com.iemr.consent.repository.audit;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.iemr.consent.data.audit.AuditLogEntry;

import jakarta.persistence.LockModeType;

/** The hash-chained audit log ({@code cm_audit_log}); insert-only in code. */
@Repository
public interface AuditLogRepository extends JpaRepository<AuditLogEntry, Long> {

	/** The last entry, locked so appends are serialised and the chain stays linear. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<AuditLogEntry> findTopByOrderByIdDesc();

	/**
	 * Central: the last entry of central's own chain, locked. Entries uploaded by vans keep their
	 * {@code VanID} and their own chain, so they are never the predecessor of a central entry.
	 */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	Optional<AuditLogEntry> findTopByVanIdIsNullOrderByIdDesc();
<<<<<<< Updated upstream

	/** Integrity check (feature 023): the next page of central's own chain, oldest first. */
=======
<<<<<<< Updated upstream
=======

	/** Integrity check: the next page of central's own chain, oldest first. */
>>>>>>> Stashed changes
	List<AuditLogEntry> findByVanIdIsNullAndIdGreaterThanOrderByIdAsc(Long afterId, Pageable page);

	/** Integrity check on a van: the next page of its one chain, oldest first. */
	List<AuditLogEntry> findByIdGreaterThanOrderByIdAsc(Long afterId, Pageable page);

	/** Integrity check at central: the vans whose entries were uploaded, each with its own chain. */
	@Query("SELECT DISTINCT a.vanId FROM AuditLogEntry a WHERE a.vanId IS NOT NULL ORDER BY a.vanId")
	List<Integer> findUploadedVanIds();

	/** Integrity check at central: the next page of one van's chain, in the van's own order. */
	@Query("SELECT a FROM AuditLogEntry a WHERE a.vanId = :van AND COALESCE(a.vanSerialNo, a.id) > :after"
			+ " ORDER BY COALESCE(a.vanSerialNo, a.id), a.id")
	List<AuditLogEntry> findVanChainPage(@Param("van") Integer vanId, @Param("after") Long after, Pageable page);

	/** Whether central's own chain holds an entry with this hash. */
	boolean existsByEntryHashAndVanIdIsNull(String entryHash);

	/** Whether a van's chain holds an entry with this hash. */
	boolean existsByEntryHashAndVanId(String entryHash, Integer vanId);

	/** Whether any entry has this hash (a van's one chain). */
	boolean existsByEntryHash(String entryHash);

	/** DPO export: one patient's entries, oldest first. */
	List<AuditLogEntry> findByBeneficiaryRegIdOrderByIdAsc(Long beneficiaryRegId);
<<<<<<< Updated upstream
=======
>>>>>>> Stashed changes
>>>>>>> Stashed changes
}
