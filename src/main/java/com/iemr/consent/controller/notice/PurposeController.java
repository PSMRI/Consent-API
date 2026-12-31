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

package com.iemr.consent.controller.notice;

import java.time.Clock;
import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.iemr.consent.model.notice.NoticePurposeView;
import com.iemr.consent.service.notice.NoticeService;
import com.iemr.consent.utils.http.TraceIdFilter;
import com.iemr.consent.utils.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;

/**
 * The purpose master (API 22, feature 013): every active purpose a project may choose, for every service line.
 * Common-API reads it for the consent configuration masters (A1) and checks configurations against it (A4, A5).
 */
@RestController
@RequestMapping(value = "/consent/v1/purposes", produces = MediaType.APPLICATION_JSON_VALUE)
public class PurposeController {

	private final NoticeService noticeService;

	private final Clock clock;

	public PurposeController(NoticeService noticeService, Clock clock) {
		this.noticeService = noticeService;
		this.clock = clock;
	}

	@Operation(summary = "Every active purpose (latest version of each), mandatory first (front-end API 22)")
	@GetMapping
	public ApiResponse<List<NoticePurposeView>> purposes(HttpServletRequest request) {
		return ApiResponse.ok(noticeService.purposes(), TraceIdFilter.currentTraceId(request), clock);
	}
}
