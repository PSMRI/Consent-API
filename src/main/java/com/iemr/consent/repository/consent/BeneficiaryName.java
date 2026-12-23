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

/**
 * A beneficiary's name parts from identity ({@code i_beneficiarydetails}), read for the beneficiary portal (feature
 * 020). Personal data: never logged.
 */
public interface BeneficiaryName {

	String getFirstName();

	String getMiddleName();

	String getLastName();

	/** First, middle and last name, blank parts left out; {@code null} when all are blank. */
	default String fullName() {
		String name = java.util.stream.Stream.of(getFirstName(), getMiddleName(), getLastName())
				.filter(part -> part != null && !part.isBlank()).map(String::trim)
				.collect(java.util.stream.Collectors.joining(" "));
		return name.isEmpty() ? null : name;
	}
}
