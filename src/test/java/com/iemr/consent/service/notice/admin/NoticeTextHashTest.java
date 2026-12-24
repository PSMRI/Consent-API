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

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.iemr.consent.data.notice.NoticeTranslation;
import com.iemr.consent.utils.crypto.Sha256;

/**
 * Feature 018: the version 2 hash equals MySQL SHA2(CONCAT_WS('\n', ...), 256) over the six sections, the patient
 * declaration and the guardian message, skipping nulls.
 */
class NoticeTextHashTest {

	@Test
	void joinsTheSectionsAndDeclarationsWithNewlinesSkippingEmptyOnes() {
		NoticeTranslation t = new NoticeTranslation();
		t.setBody("Body");
		t.setRetention("Kept 5 years");
		t.setGrievanceInfo("Officer");
		t.setDeclaration("I agree");

		assertThat(NoticeTextHash.of(t)).isEqualTo(Sha256.hex("Body\nKept 5 years\nOfficer\nI agree"));
	}

	@Test
	void everySectionCounts() {
		NoticeTranslation t = new NoticeTranslation();
		t.setBody("a");
		t.setDataItems("b");
		t.setRetention("c");
		t.setRecipients("d");
		t.setWithdrawalInfo("e");
		t.setGrievanceInfo("f");
		t.setDeclaration("g");
		t.setRepresentativeDeclaration("h");
		assertThat(NoticeTextHash.of(t)).isEqualTo(Sha256.hex("a\nb\nc\nd\ne\nf\ng\nh"));
	}

	@Test
	void applySetsTheHashAndVersionTwo() {
		NoticeTranslation t = new NoticeTranslation();
		t.setBody("a");
		assertThat(t.getTextHashVersion()).as("default for rows written before feature 018").isEqualTo(1);

		NoticeTextHash.apply(t);

		assertThat(t.getTextHash()).isEqualTo(Sha256.hex("a"));
		assertThat(t.getTextHashVersion()).isEqualTo(NoticeTextHash.VERSION).isEqualTo(2);
	}
}
