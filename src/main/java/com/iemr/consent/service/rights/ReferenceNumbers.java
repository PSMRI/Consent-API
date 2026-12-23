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

package com.iemr.consent.service.rights;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.function.Predicate;

/** Reference numbers of rights requests: {@code RR} + India date {@code yyMMdd} + 5 random digits, redrawn if taken. */
public final class ReferenceNumbers {

	static final int MAX_ATTEMPTS = 5;

	private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");

	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyMMdd");

	private static final SecureRandom RANDOM = new SecureRandom();

	private ReferenceNumbers() {
	}

	/** A reference number not yet taken; {@link IllegalStateException} if every attempt was (in practice never). */
	public static String next(Clock clock, Predicate<String> taken) {
		String date = LocalDate.now(clock.withZone(INDIA)).format(DATE);
		for (int i = 0; i < MAX_ATTEMPTS; i++) {
			String ref = "RR" + date + String.format("%05d", RANDOM.nextInt(100_000));
			if (!taken.test(ref)) {
				return ref;
			}
		}
		throw new IllegalStateException("No free reference number");
	}
}
