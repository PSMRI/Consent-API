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

package com.iemr.consent.model.rights;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.iemr.consent.config.RightsProperties;
import com.iemr.consent.data.rights.RightsDecision;
import com.iemr.consent.data.rights.RightsRequest;
import com.iemr.consent.model.portal.PortalErasureRequest;

/** Rights request bodies hide remarks and notes; KEEP needs a legal reason. */
class RightsModelsTest {

	@Test
	void keepNeedsALegalReason() {
		assertThat(new RightsDecisionRequest(RightsDecision.KEEP, null, null).isLegalReason()).isFalse();
		assertThat(new RightsDecisionRequest(RightsDecision.KEEP, " ", null).isLegalReason()).isFalse();
		assertThat(new RightsDecisionRequest(RightsDecision.KEEP, "Retention", null).isLegalReason()).isTrue();
		assertThat(new RightsDecisionRequest(RightsDecision.DELETE, null, null).isLegalReason()).isTrue();
	}

	@Test
	void textsAreNeverPrinted() {
		assertThat(new RightsDecisionRequest(RightsDecision.KEEP, "r", "secret note").toString())
				.doesNotContain("secret");
		assertThat(new RightsCompletionRequest("secret note").toString()).doesNotContain("secret");
		assertThat(new ErasureRequest(1001L, List.of(), "secret remark", "MMU", 1, 2).toString())
				.doesNotContain("secret");
		assertThat(new PortalErasureRequest("secret remark").toString()).doesNotContain("secret");
		RightsRequest request = new RightsRequest();
		request.setReferenceNo("RR26122312345");
		request.setRemarksEncrypted("CIPHER-TEXT");
		assertThat(request.toString()).contains("RR26122312345").doesNotContain("CIPHER-TEXT");
		assertThat(RightsProperties.DEFAULTS.dueDays()).isEqualTo(30);
	}
}
