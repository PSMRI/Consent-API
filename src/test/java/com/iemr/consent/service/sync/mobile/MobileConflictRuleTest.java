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

package com.iemr.consent.service.sync.mobile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.iemr.consent.data.consent.Consent;
import com.iemr.consent.data.consent.EventType;
import com.iemr.consent.data.consent.PurposeStatus;
import com.iemr.consent.repository.consent.ConsentPurposeRepository;
import com.iemr.consent.repository.consent.ConsentRepository;
import com.iemr.consent.support.PrincipalFixtures;
import com.iemr.consent.support.TestFixtures;
import com.iemr.consent.utils.exception.ConsentApiException;
import com.iemr.consent.utils.exception.ErrorCode;

class MobileConflictRuleTest {

	private static final long BEN = PrincipalFixtures.BEN;

	private static final Instant ROW_TIME = TestFixtures.NOW.minusSeconds(3600);

	private ConsentPurposeRepository decisions;

	private ConsentRepository consents;

	private MobileConflictRule rule;

	@BeforeEach
	void setUp() {
		decisions = mock(ConsentPurposeRepository.class);
		consents = mock(ConsentRepository.class);
		rule = new MobileConflictRule(decisions, consents);
		when(decisions.findByBeneficiaryRegIdAndCurrentTrue(BEN)).thenReturn(List.of(
				PrincipalFixtures.row("c-1", "P-REG", PurposeStatus.GRANTED, 2, null),
				PrincipalFixtures.row("c-2", "P-REM", PurposeStatus.GRANTED, 5, null)));
	}

	private void events(Instant regTime, EventType regType, Instant remTime) {
		Consent reg = PrincipalFixtures.event("c-1", regTime);
		reg.setEventType(regType);
		Consent rem = PrincipalFixtures.event("c-2", remTime);
		when(consents.findByConsentIdIn(any())).thenReturn(List.of(reg, rem));
	}

	@Test
	@DisplayName("Older current decisions: the row wins and gets their current versions")
	void olderDecisionsGiveTheirVersions() {
		events(ROW_TIME.minusSeconds(60), EventType.NEW, ROW_TIME.minusSeconds(60));

		assertThat(rule.check(BEN, null, ROW_TIME, true)).isEqualTo(Map.of("P-REG", 2, "P-REM", 5));
		assertThat(rule.check(BEN, Set.of("P-REM"), ROW_TIME, false)).isEqualTo(Map.of("P-REM", 5));
	}

	@Test
	@DisplayName("M8: a decision captured after the row stays current; the row is refused for that purpose")
	void newerDecisionRefusesTheRow() {
		events(ROW_TIME.minusSeconds(60), EventType.NEW, ROW_TIME.plusSeconds(1));

		assertThatThrownBy(() -> rule.check(BEN, null, ROW_TIME, true)).isInstanceOf(ConsentApiException.class)
				.extracting("errorCode", "purposeCode").containsExactly(ErrorCode.STALE_VERSION, "P-REM");
		assertThat(rule.check(BEN, Set.of("P-REG"), ROW_TIME, false)).containsOnlyKeys("P-REG");
	}

	@Test
	@DisplayName("M8 on equal times: a withdrawal wins over a consent, a consent does not win over a withdrawal")
	void equalTimes() {
		events(ROW_TIME, EventType.WITHDRAWAL, ROW_TIME);

		assertThat(rule.check(BEN, null, ROW_TIME, true)).containsOnlyKeys("P-REG", "P-REM");
		assertThatThrownBy(() -> rule.check(BEN, Set.of("P-REG"), ROW_TIME, false))
				.isInstanceOf(ConsentApiException.class).extracting("purposeCode").isEqualTo("P-REG");
		assertThat(rule.check(BEN, Set.of("P-REM"), ROW_TIME, false)).containsOnlyKeys("P-REM");
	}

	@Test
	void noCurrentDecisionGivesNoVersions() {
		assertThat(rule.check(BEN, Set.of("P-SHR"), ROW_TIME, true)).isEmpty();
		verify(consents, never()).findByConsentIdIn(any());
	}
}
