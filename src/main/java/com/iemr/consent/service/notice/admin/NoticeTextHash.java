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

package com.iemr.consent.service.notice.admin;

import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.iemr.consent.data.notice.NoticeTranslation;
import com.iemr.consent.utils.crypto.Sha256;

/**
 * The {@code TextHash} of a notice translation. Version 2 (feature 018, the one every new row gets): SHA-256 of the
 * six text sections, the patient declaration and the guardian message, joined with a newline, skipping empty (null)
 * sections, like MySQL {@code SHA2(CONCAT_WS('\n', ...), 256)}. Version 1 (feature 006, research R10) covered only
 * the six sections; rows hashed that way keep their stored hash, since consents point at it. API 7 compares the
 * client's hash with the stored one.
 */
public final class NoticeTextHash {

	/** The {@code TextHashVersion} of rows hashed by {@link #of}. */
	public static final int VERSION = 2;

	private NoticeTextHash() {
	}

	/** The version 2 hash of the row's current text. */
	public static String of(NoticeTranslation t) {
		return Sha256.hex(Stream.of(t.getBody(), t.getDataItems(), t.getRetention(), t.getRecipients(),
				t.getWithdrawalInfo(), t.getGrievanceInfo(), t.getDeclaration(),
				t.getRepresentativeDeclaration()).filter(Objects::nonNull)
				.collect(Collectors.joining("\n")));
	}

	/** Sets the row's hash and {@code TextHashVersion} from its current text. */
	public static void apply(NoticeTranslation t) {
		t.setTextHash(of(t));
		t.setTextHashVersion(VERSION);
	}
}
