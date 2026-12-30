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

package com.iemr.consent.model.audit;

/**
<<<<<<< Updated upstream
 * Why the DPO exports a patient's records (feature 023). A fixed list, because the audit log can never be changed and
=======
 * Why the DPO exports a patient's records. A fixed list, because the audit log can never be changed and
>>>>>>> Stashed changes
 * must hold no personal data, which free text could bring in.
 */
public enum ExportReason {

	/** The patient, or someone acting for them, asked for their records. */
	PATIENT_REQUEST,

	/** A complaint or a dispute about the consent. */
	COMPLAINT,

	/** An internal or external audit. */
	AUDIT,

	/** A regulator, a court or another authority asked. */
	REGULATOR_REQUEST,

	/** Investigation of a suspected data breach. */
	DATA_BREACH
}
