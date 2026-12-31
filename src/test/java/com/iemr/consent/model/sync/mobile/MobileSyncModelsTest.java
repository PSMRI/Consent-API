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

package com.iemr.consent.model.sync.mobile;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Timestamp;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.iemr.consent.data.consent.Decision;
import com.iemr.consent.model.consent.SaveConsentRequest;
import com.iemr.consent.model.principal.PreferenceRequest;
import com.iemr.consent.model.principal.PurposeSelection;
import com.iemr.consent.model.principal.WithdrawalRequest;
import com.iemr.consent.support.ConsentFixtures;
import com.iemr.consent.support.TestFixtures;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;

class MobileSyncModelsTest {

	private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

	private final SaveConsentRequest consent = ConsentFixtures.request().build();

	private final PreferenceRequest preference = new PreferenceRequest(List.of("P-REM"), Decision.DENY,
			Map.of("P-REM", 1), null, null, null, null, null);

	private final WithdrawalRequest withdrawal = new WithdrawalRequest(PurposeSelection.everything(), Map.of(), null,
			null, null, null, null, null);

	private MobileSyncRow row(MobileRowType type, SaveConsentRequest c, PreferenceRequest p, WithdrawalRequest w) {
		return new MobileSyncRow(ID, type, 1001L, TestFixtures.NOW, c, p, w);
	}

	@Test
	void eachTypeCarriesExactlyItsOwnBody() {
		assertThat(row(MobileRowType.CONSENT, consent, null, null).isBodyMatchingType()).isTrue();
		assertThat(row(MobileRowType.CONSENT, null, null, null).isBodyMatchingType()).isFalse();
		assertThat(row(MobileRowType.CONSENT, consent, preference, null).isBodyMatchingType()).isFalse();
		assertThat(row(MobileRowType.CONSENT, consent, null, withdrawal).isBodyMatchingType()).isFalse();
		assertThat(row(MobileRowType.PREFERENCE, null, preference, null).isBodyMatchingType()).isTrue();
		assertThat(row(MobileRowType.PREFERENCE, null, null, null).isBodyMatchingType()).isFalse();
		assertThat(row(MobileRowType.PREFERENCE, consent, preference, null).isBodyMatchingType()).isFalse();
		assertThat(row(MobileRowType.PREFERENCE, null, preference, withdrawal).isBodyMatchingType()).isFalse();
		assertThat(row(MobileRowType.WITHDRAWAL, null, null, withdrawal).isBodyMatchingType()).isTrue();
		assertThat(row(MobileRowType.WITHDRAWAL, null, null, null).isBodyMatchingType()).isFalse();
		assertThat(row(MobileRowType.WITHDRAWAL, consent, null, withdrawal).isBodyMatchingType()).isFalse();
		assertThat(row(MobileRowType.WITHDRAWAL, null, preference, withdrawal).isBodyMatchingType()).isFalse();
		assertThat(row(null, null, null, null).isBodyMatchingType()).isTrue();
	}

	@Test
	void changesNeedAPatientAndATime() {
		assertThat(row(MobileRowType.CONSENT, consent, null, null).isChangeTargetPresent()).isTrue();
		assertThat(row(null, null, null, null).isChangeTargetPresent()).isTrue();
		assertThat(row(MobileRowType.WITHDRAWAL, null, null, withdrawal).isChangeTargetPresent()).isTrue();
		assertThat(new MobileSyncRow(ID, MobileRowType.WITHDRAWAL, null, TestFixtures.NOW, null, null, withdrawal)
				.isChangeTargetPresent()).isFalse();
		assertThat(new MobileSyncRow(ID, MobileRowType.PREFERENCE, 1001L, null, null, preference, null)
				.isChangeTargetPresent()).isFalse();
	}

	@Test
	void captureTimeComesFromTheConsentOrTheRow() {
		SaveConsentRequest earlier = ConsentFixtures.request().capturedAt(TestFixtures.NOW.minusSeconds(60)).build();
		assertThat(row(MobileRowType.CONSENT, earlier, null, null).captureTime())
				.isEqualTo(TestFixtures.NOW.minusSeconds(60));
		assertThat(row(MobileRowType.CONSENT, null, null, null).captureTime()).isEqualTo(TestFixtures.NOW);
		assertThat(row(MobileRowType.WITHDRAWAL, null, null, withdrawal).captureTime()).isEqualTo(TestFixtures.NOW);
		assertThat(row(MobileRowType.CONSENT, consent, null, null).toString())
				.isEqualTo("MobileSyncRow[localId=" + ID + ", type=CONSENT]");
	}

	@Test
	void rejectedResultCarriesTheRefusal() {
		MobileSyncRowResult result = MobileSyncRowResult.rejected(ID,
				new ConsentApiException(ErrorCode.STALE_VERSION, "newer", "P-REM", null));
		assertThat(result).isEqualTo(new MobileSyncRowResult(ID, MobileRowStatus.REJECTED, null, "STALE_VERSION",
				"newer", "P-REM", null));
	}

	@Test
	void windowMustNotBeReversed() {
		Timestamp early = Timestamp.from(TestFixtures.NOW.minusSeconds(60));
		Timestamp late = Timestamp.from(TestFixtures.NOW);
		assertThat(new MobileGetAllRequest(null, early, late, null).isWindowValid()).isTrue();
		assertThat(new MobileGetAllRequest(null, late, late, null).isWindowValid()).isTrue();
		assertThat(new MobileGetAllRequest(null, late, early, null).isWindowValid()).isFalse();
		assertThat(new MobileGetAllRequest(null, null, early, null).isWindowValid()).isTrue();
		assertThat(new MobileGetAllRequest(null, early, null, null).isWindowValid()).isTrue();
	}
}
