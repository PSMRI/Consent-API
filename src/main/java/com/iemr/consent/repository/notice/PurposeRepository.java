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

package com.iemr.consent.repository.notice;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.iemr.consent.data.notice.Purpose;

/** Purposes ({@code cm_purpose}) and the service lines they are mapped to ({@code cm_purpose_serviceline}). */
@Repository
public interface PurposeRepository extends JpaRepository<Purpose, Long> {

	List<Purpose> findByPurposeCodeInAndActiveTrueAndDeletedFalse(Collection<String> purposeCodes);

	/** Every active purpose, all versions (feature 013, API 22). */
	List<Purpose> findByActiveTrueAndDeletedFalse();

	/**
	 * Codes mapped to a service line in Admin-UI (feature 016), matched on the service line name, case ignored.
	 * Removed mappings are left out; whether the purpose is active is checked by the caller.
	 */
	@Query(value = "SELECT DISTINCT PurposeCode FROM cm_purpose_serviceline "
			+ "WHERE UPPER(ServiceLine) = UPPER(:serviceLine) AND Deleted = 0", nativeQuery = true)
	List<String> findCodesForServiceLine(@Param("serviceLine") String serviceLine);
}
