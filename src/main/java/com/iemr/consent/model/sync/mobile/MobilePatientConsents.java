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

import java.util.List;

import com.iemr.consent.model.principal.ConsentEventView;
import com.iemr.consent.model.principal.CurrentDecisionView;
import com.iemr.consent.model.principal.PendingAction;

/**
 * One patient in the FLW mobile downsync, in the shapes of the patient's consents view.
 *
 * @param beneficiaryRegId the patient
 * @param current          the patient's current decision per purpose (from all of their events)
 * @param events           the patient's events created in the window, by anyone, oldest first
 * @param pendingActions   consent still needed at registration ({@code []} when none)
 */
public record MobilePatientConsents(Long beneficiaryRegId, List<CurrentDecisionView> current,
		List<ConsentEventView> events, List<PendingAction> pendingActions) {
}
