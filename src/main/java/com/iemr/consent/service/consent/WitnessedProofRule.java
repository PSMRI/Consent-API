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

package com.iemr.consent.service.consent;

import java.util.List;

import org.springframework.stereotype.Component;

import com.iemr.consent.data.consent.ConsentMode;
import com.iemr.consent.data.consent.ConsentingParty;
import com.iemr.consent.data.evidence.ConsentEvidence;
import com.iemr.consent.model.consent.SaveConsentRequest;
import com.iemr.consent.utils.auth.AuthenticatedUser;

/**
 * WITNESSED mode ("Guardian / Representative"): with consenting party SELF, the representative's name and
 * relationship in the witness fields (proposal §3.1, M3). With consenting party GUARDIAN the guardian is the
 * representative: the guardian block ({@link GuardianRule}) carries the name and relationship, and the witness
 * fields are optional.
 */
@Component
public class WitnessedProofRule implements ModeProofRule {

	@Override
	public ConsentMode mode() {
		return ConsentMode.WITNESSED;
	}

	@Override
	public void check(SaveConsentRequest request, AuthenticatedUser user, List<ConsentEvidence> evidence) {
		if (request.consentingParty() == ConsentingParty.GUARDIAN) {
			return;
		}
		if (request.proof() == null || ConsentRules.blank(request.proof().witnessName())
				|| ConsentRules.blank(request.proof().witnessRelationship())) {
			throw ConsentRules.invalid("proof.witnessName", "witness name and relationship are required");
		}
	}
}
