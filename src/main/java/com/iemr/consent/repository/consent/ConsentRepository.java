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

package com.iemr.consent.repository.consent;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.iemr.consent.data.consent.Consent;
import com.iemr.consent.data.consent.EventType;

/** Consent events ({@code cm_consent}); insert-only in code. */
@Repository
public interface ConsentRepository extends JpaRepository<Consent, String> {

	/**
	 * The beneficiary's name from identity (same database, {@code db_identity}), for the beneficiary portal (feature
	 * 020): the newest mapping of the registration ID that is not deleted. Empty when identity has no row yet.
	 */
	@Query(value = "SELECT d.FirstName AS firstName, d.MiddleName AS middleName, d.LastName AS lastName"
			+ " FROM i_beneficiarymapping m JOIN i_beneficiarydetails d ON m.BenDetailsId = d.BeneficiaryDetailsID"
			+ " WHERE m.BenRegId = :benRegId AND m.Deleted = 0 ORDER BY m.BenMapId DESC LIMIT 1", nativeQuery = true)
	Optional<BeneficiaryName> findBeneficiaryName(@Param("benRegId") Long benRegId);

	Optional<Consent> findByCapturedByAndRequestKey(Long capturedBy, String requestKey);

	/** A patient's consent events, newest first (API 8 history). */
	List<Consent> findByBeneficiaryRegIdOrderByServerReceivedAtDesc(Long beneficiaryRegId);

	List<Consent> findByConsentIdIn(Collection<String> consentIds);

	/** Whether the patient has any consent event other than this type: a non-LEGACY one was taken in the app. */
	boolean existsByBeneficiaryRegIdAndEventTypeNot(Long beneficiaryRegId, EventType eventType);

	/** The patient's newest event of this type by capture time (the newest legacy consent, feature 008). */
	Optional<Consent> findFirstByBeneficiaryRegIdAndEventTypeOrderByCapturedAtDesc(Long beneficiaryRegId,
			EventType eventType);

	/**
	 * Every event the server received in a window, by anyone, for the patients a user has ever recorded a consent
	 * event for, oldest first (feature 012, API 21): the ASHA's own work plus later changes to her patients elsewhere.
	 * The window is on {@code ServerReceivedAt}, written by Consent-API from its clock like the window's bounds;
	 * {@code CreatedDate} is the database's default in the database server's time zone, which may differ (UAT).
	 */
	@Query("select c from Consent c where c.deleted = false and c.serverReceivedAt between :from and :to"
			+ " and c.beneficiaryRegId in (select o.beneficiaryRegId from Consent o"
			+ " where o.createdBy = :user and o.deleted = false) order by c.serverReceivedAt asc")
	List<Consent> findChangesForPatientsOf(@Param("user") String createdBy, @Param("from") Instant from,
			@Param("to") Instant to);

	/**
	 * Withdrawals captured since {@code since} that have no review yet (feature 021): van withdrawals uploaded to
	 * central, or any missed. At most 500 a run, oldest first.
	 */
	@Query(value = "SELECT c.* FROM cm_consent c WHERE c.EventType = 'WITHDRAWAL' AND c.CapturedAt >= :since"
			+ " AND NOT EXISTS (SELECT 1 FROM cm_rights_request r WHERE r.SourceKey = CONCAT('W:', c.ConsentID))"
			+ " ORDER BY c.CapturedAt LIMIT 500", nativeQuery = true)
	List<Consent> findWithdrawalsWithoutReview(@Param("since") Instant since);
}
