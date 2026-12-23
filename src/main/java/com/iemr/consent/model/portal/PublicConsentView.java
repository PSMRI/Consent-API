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

import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.iemr.consent.data.consent.ConsentMode;
import com.iemr.consent.data.consent.ConsentingParty;
import com.iemr.consent.data.consent.Decision;
import com.iemr.consent.data.consent.EventType;
import com.iemr.consent.data.consent.PurposeStatus;
import com.iemr.consent.model.consent.ConsentDetail;
import com.iemr.consent.model.rights.RightsRequestView;

/**
 * One consent as the beneficiary sees it (portal API P3, feature 020): what was agreed, when, in which language, the
 * notice shown and each purpose with its state today. No staff, guardian, witness, device or evidence details; the
 * phone is masked.
 *
 * @param consentId        the consent ID in the SMS
 * @param beneficiaryName  the beneficiary's full name from identity; {@code null} when identity has none yet
 * @param eventType        NEW, UPDATE, RENEWAL, WITHDRAWAL or LEGACY
 * @param consentingParty  SELF or GUARDIAN
 * @param mode             how the consent was taken
 * @param languageCode     language the notice was shown in
 * @param capturedAt       when the consent was taken
 * @param serviceLine      HWC, MMU, TM or FLW
 * @param projectId        project, when the notice was a project's
 * @param notice           the notice shown, in that language; {@code null} if it is no longer stored
 * @param purposes         each purpose decided in this event
 * @param withdrawalReason reason code of a WITHDRAWAL event
 * @param smsPhone         the phone the SMS went to, masked
 */
public record PublicConsentView(String consentId, String beneficiaryName, EventType eventType,
		ConsentingParty consentingParty, ConsentMode mode, String languageCode, Instant capturedAt,
		String serviceLine, Integer projectId, Notice notice, List<Purpose> purposes, String withdrawalReason,
		String smsPhone, List<RightsRequestView> erasureRequests) {

	/** The notice shown, in the language shown. */
	public record Notice(Integer versionNo, Instant publishedAt, String languageName, String body, String dataItems,
			String recipients, String retention, String withdrawalInfo, String grievanceInfo) {
	}

	/**
	 * One purpose: the decision given in this consent ({@code status}, {@code current} false once replaced) and
	 * the patient's decision today ({@code statusNow}, e.g. WITHDRAWN, since {@code statusNowSince});
	 * {@code canWithdraw} when it is granted today (P4).
	 */
	public record Purpose(String purposeCode, String name, String description, boolean isMandatory,
			Decision decision, PurposeStatus status, boolean current, Instant validUntil, PurposeStatus statusNow,
			Instant statusNowSince, boolean canWithdraw) {
	}

	/** A purpose's decision today. */
	public record Now(PurposeStatus status, Instant since) {
	}

	/** The beneficiary's part of a consent read in full, with their name and each purpose's state today. */
	public static PublicConsentView from(ConsentDetail d, String beneficiaryName, Map<String, Now> today,
			List<RightsRequestView> erasureRequests) {
		ConsentDetail.NoticeShown n = d.notice();
		Notice notice = n == null ? null
				: new Notice(n.versionNo(), n.publishedAt(), n.languageName(), n.body(), n.dataItems(),
						n.recipients(), n.retention(), n.withdrawalInfo(), n.grievanceInfo());
		List<Purpose> purposes = d.purposes().stream()
				.map(p -> {
					Now now = today.get(p.purposeCode());
					PurposeStatus statusNow = now == null ? null : now.status();
					return new Purpose(p.purposeCode(), p.name(), p.description(), p.isMandatory(), p.decision(),
							p.status(), p.current(), p.validUntil(), statusNow, now == null ? null : now.since(),
							statusNow == PurposeStatus.GRANTED);
				})
				.toList();
		ConsentDetail.Capture capture = d.capture();
		return new PublicConsentView(d.consentId(), beneficiaryName, d.eventType(), d.consentingParty(), d.mode(),
				d.languageCode(), capture.capturedAt(), capture.serviceLine(), capture.projectId(), notice, purposes,
				d.withdrawal() == null ? null : d.withdrawal().reason(),
				d.notification() == null ? null : d.notification().maskedPhone(), erasureRequests);
	}
}
