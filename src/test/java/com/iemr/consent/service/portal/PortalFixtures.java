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

package com.iemr.consent.service.portal;

import java.time.Instant;
import java.util.List;

import com.iemr.consent.data.consent.Channel;
import com.iemr.consent.data.consent.ConsentMode;
import com.iemr.consent.data.consent.ConsentingParty;
import com.iemr.consent.data.consent.Decision;
import com.iemr.consent.data.consent.EventType;
import com.iemr.consent.data.consent.PurposeStatus;
import com.iemr.consent.data.consent.SyncStatus;
import com.iemr.consent.data.notice.NoticeContext;
import com.iemr.consent.data.notify.NotificationStatus;
import com.iemr.consent.model.consent.ConsentDetail;
import com.iemr.consent.model.consent.NotificationResult;

/** Consents read in full, for the portal tests (feature 020). */
public final class PortalFixtures {

	public static final Instant AT = Instant.parse("2026-12-22T05:30:00Z");

	private PortalFixtures() {
	}

	public static ConsentDetail detail(String id) {
		return detail(id, notice(), new NotificationResult(NotificationStatus.SENT, "******3210"), null);
	}

	public static ConsentDetail detail(String id, ConsentDetail.NoticeShown notice, NotificationResult sms,
			ConsentDetail.Withdrawal withdrawal) {
		ConsentDetail.Capture capture = new ConsentDetail.Capture(42L, AT, AT, false, 1, 3, 2, 4, "MMU", "van-07",
				null, SyncStatus.SYNCED);
		List<ConsentDetail.PurposeDecision> purposes = List.of(new ConsentDetail.PurposeDecision("P-REG",
				"Registration", "To register you", "CONSENT", true, true, Decision.GRANT, PurposeStatus.GRANTED, 1,
				true, null));
		return new ConsentDetail(id, 1001L, EventType.NEW, ConsentingParty.SELF, Channel.FACILITY,
				ConsentMode.SELF_READ, "hi", "hash", capture, notice, purposes, null, List.of(), sms, withdrawal);
	}

	public static ConsentDetail.NoticeShown notice() {
		return new ConsentDetail.NoticeShown(17L, "REG", 8, NoticeContext.REGISTRATION, 3, AT, "Hindi", "body",
				"items", "recipients", "retention", "withdraw", "grievance");
	}
}
