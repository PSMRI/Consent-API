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

package com.iemr.consent.repository.rights;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.iemr.consent.data.rights.RightsRequest;
import com.iemr.consent.data.rights.RightsRequestType;
import com.iemr.consent.data.rights.RightsStatus;

import jakarta.persistence.LockModeType;

/** Rights requests: withdrawal reviews and erasure requests (feature 021). */
@Repository
public interface RightsRequestRepository extends JpaRepository<RightsRequest, Long> {

	Optional<RightsRequest> findByReferenceNo(String referenceNo);

	/** The request, locked for a decision or its completion. */
	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("SELECT r FROM RightsRequest r WHERE r.referenceNo = :ref")
	Optional<RightsRequest> findLockedByReferenceNo(@Param("ref") String referenceNo);

	Optional<RightsRequest> findBySourceKey(String sourceKey);

	boolean existsByReferenceNo(String referenceNo);

	List<RightsRequest> findByBeneficiaryRegIdOrderByRaisedAtDesc(Long beneficiaryRegId);

	/** The review queue, oldest due first; {@code null} filters match everything. */
	@Query("SELECT r FROM RightsRequest r WHERE (:status IS NULL OR r.status = :status)"
			+ " AND (:type IS NULL OR r.requestType = :type) ORDER BY r.dueAt ASC, r.rightsRequestId ASC")
	Page<RightsRequest> search(@Param("status") RightsStatus status, @Param("type") RightsRequestType type,
			Pageable pageable);
}
