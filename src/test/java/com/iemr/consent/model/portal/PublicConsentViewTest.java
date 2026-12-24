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

package com.iemr.consent.model.portal;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.iemr.consent.data.consent.Decision;
import com.iemr.consent.data.consent.EventType;
import com.iemr.consent.data.consent.PurposeStatus;
import com.iemr.consent.model.consent.ConsentDetail;
import com.iemr.consent.model.principal.PurposeSelection;
import com.iemr.consent.service.portal.PortalFixtures;

/** Feature 020: what the beneficiary sees of a consent. */
class PublicConsentViewTest {

	@Test
	void theBeneficiaryPartOfAConsent() {
		PublicConsentView view = PublicConsentView.from(PortalFixtures.detail("26122212345"), "Ramesh Kumar",
				Map.of("P-REG", new PublicConsentView.Now(PurposeStatus.GRANTED, PortalFixtures.AT)), java.util.List.of());

		assertThat(view.consentId()).isEqualTo("26122212345");
		assertThat(view.beneficiaryName()).isEqualTo("Ramesh Kumar");
		assertThat(view.eventType()).isEqualTo(EventType.NEW);
		assertThat(view.capturedAt()).isEqualTo(PortalFixtures.AT);
		assertThat(view.serviceLine()).isEqualTo("MMU");
		assertThat(view.projectId()).isEqualTo(3);
		assertThat(view.languageCode()).isEqualTo("hi");
		assertThat(view.notice().versionNo()).isEqualTo(8);
		assertThat(view.notice().body()).isEqualTo("body");
		assertThat(view.notice().grievanceInfo()).isEqualTo("grievance");
		assertThat(view.purposes()).singleElement().satisfies(p -> {
			assertThat(p.purposeCode()).isEqualTo("P-REG");
			assertThat(p.name()).isEqualTo("Registration");
			assertThat(p.decision()).isEqualTo(Decision.GRANT);
			assertThat(p.current()).isTrue();
			assertThat(p.statusNow()).isEqualTo(PurposeStatus.GRANTED);
			assertThat(p.statusNowSince()).isEqualTo(PortalFixtures.AT);
			assertThat(p.canWithdraw()).isTrue();
		});
		assertThat(view.smsPhone()).isEqualTo("******3210");
		assertThat(view.withdrawalReason()).isNull();
	}

	@Test
	void noNoticeNoSmsAndAWithdrawalReason() {
		PublicConsentView view = PublicConsentView.from(PortalFixtures.detail("26122212345", null, null,
				new ConsentDetail.Withdrawal("NO_LONGER_NEEDED", "private remarks")), null,
				Map.of("P-REG", new PublicConsentView.Now(PurposeStatus.WITHDRAWN, PortalFixtures.AT)), java.util.List.of());

		assertThat(view.notice()).isNull();
		assertThat(view.smsPhone()).isNull();
		assertThat(view.withdrawalReason()).isEqualTo("NO_LONGER_NEEDED");
		assertThat(view.purposes()).singleElement().satisfies(p -> {
			assertThat(p.statusNow()).isEqualTo(PurposeStatus.WITHDRAWN);
			assertThat(p.canWithdraw()).isFalse();
		});
		assertThat(PublicConsentView.from(PortalFixtures.detail("26122212345"), null, Map.of(), java.util.List.of())
				.purposes())
				.singleElement().satisfies(p -> {
					assertThat(p.statusNow()).isNull();
					assertThat(p.statusNowSince()).isNull();
					assertThat(p.canWithdraw()).isFalse();
				});
		assertThat(view.toString()).doesNotContain("private remarks");
	}

	@Test
	void requestsHidePhoneAndToken() {
		assertThat(new PortalOtpRequest("9876543210").toString()).doesNotContain("9876543210");
		assertThat(new PortalTokenView("secret", 900).toString()).doesNotContain("secret");
		assertThat(new PortalWithdrawalRequest(PurposeSelection.everything(), "R", "my remarks").toString())
				.doesNotContain("my remarks");
	}
}
