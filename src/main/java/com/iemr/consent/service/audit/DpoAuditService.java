/*
<<<<<<< Updated upstream
 * AMRIT – Accessible Medical Records via Integrated Technology
=======
 * AMRIT – Accessible Medical Records via Integrated Technologies
>>>>>>> Stashed changes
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

package com.iemr.consent.service.audit;

import com.iemr.consent.model.audit.AuditIntegrityReport;
import com.iemr.consent.model.audit.DpoExport;
import com.iemr.consent.model.audit.ExportReason;
import com.iemr.consent.utils.auth.AuthenticatedUser;

<<<<<<< Updated upstream
/** The DPO's tools for audits and regulator requests (feature 023). */
=======
/** The DPO's tools for audits and regulator requests. */
>>>>>>> Stashed changes
public interface DpoAuditService {

	/** Checks every audit-log chain on this server. */
	AuditIntegrityReport verifyAuditLog();

	/** One patient's consent history, proofs, audit entries and their integrity check; the export is audited with its reason. */
	DpoExport export(Long benRegId, ExportReason reason, AuthenticatedUser user, String sourceIp);
}
