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

package com.iemr.consent.data;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

import com.iemr.consent.data.audit.AuditLogEntry;
import com.iemr.consent.data.consent.Consent;
import com.iemr.consent.data.consent.ConsentPurpose;
import com.iemr.consent.data.consent.GuardianLink;
import com.iemr.consent.data.evidence.ConsentEvidence;
import com.iemr.consent.data.grant.AccessGrant;
import com.iemr.consent.data.legacy.LegacyBatch;
import com.iemr.consent.data.legacy.LegacyBatchStatus;
import com.iemr.consent.data.legacy.LegacyRow;
import com.iemr.consent.data.legacy.LegacyRowStatus;
import com.iemr.consent.data.evidence.EvidenceType;
import com.iemr.consent.data.notice.Language;
import com.iemr.consent.data.notice.Notice;
import com.iemr.consent.data.notify.ConsentNotification;
import com.iemr.consent.data.notice.NoticePurpose;
import com.iemr.consent.data.notice.NoticePurposeId;
import com.iemr.consent.data.notice.NoticeRequest;
import com.iemr.consent.data.notice.NoticeRequestAction;
import com.iemr.consent.data.notice.NoticeTranslation;
import com.iemr.consent.data.notice.Purpose;
import com.iemr.consent.data.notice.PurposeTranslation;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Table;

/**
 * Entities must map exactly the columns of AMRIT-DB {@code V33}–{@code V44} (data-model.md); every cm_ entity,
 * append-only ones included, carries the 12 standard AMRIT columns (feature 009). Checked by reflection, no
 * database needed.
 */
class EntityMappingTest {

	private static final Set<String> VAN_SYNC = Set.of("Processed", "VanSerialNo", "VanID", "VehicalNo",
			"ParkingPlaceID", "SyncedBy", "SyncedDate");

	private static final Set<String> AUDIT = Set.of("CreatedBy", "CreatedDate", "ModifiedBy", "LastModDate",
			"Deleted", "Processed", "VanSerialNo", "VanID", "VehicalNo", "ParkingPlaceID", "SyncedBy",
			"SyncedDate");

	private static final Map<Class<?>, List<String>> EXPECTED = Map.of(
			Purpose.class, List.of("cm_purpose", "PurposeID", "PurposeCode", "Version", "Name",
					"Description",
					"LegalBasis", "IsMandatory", "IsWithdrawable", "ValidityDays", "IsActive"),
			Notice.class, List.of("cm_notice", "NoticeVersionID", "NoticeCode", "VersionNo", "Context",
					"IsMaterial", "Status", "ApprovedBy", "PublishedAt", "ProjectID",
							"GrievanceOfficerName",
					"GrievancePhone", "GrievanceEmail", "GrievanceAddress",
							"GrievanceOfficeHours"),
			NoticeTranslation.class, List.of("cm_notice_translation", "TranslationID", "NoticeVersionID",
					"LanguageCode", "LanguageName", "Body", "DataItems", "Retention",
							"Recipients",
					"WithdrawalInfo", "GrievanceInfo", "TextHash", "AudioRef",
							"HelplineScript", "Declaration",
					"RepresentativeDeclaration", "TextHashVersion",
					"DeclarationAudioRef", "RepresentativeDeclarationAudioRef", "AudioSHA256",
					"DeclarationAudioSHA256", "RepresentativeDeclarationAudioSHA256"),
			NoticePurpose.class, List.of("cm_notice_purpose", "NoticeVersionID", "PurposeCode",
					"DisplayRank"),
			Consent.class, List.of("cm_consent", "ConsentID", "BeneficiaryRegID", "EventType",
					"ConsentingParty", "NoticeVersionID", "LanguageCode", "TextHash",
							"Channel", "Mode",
					"CapturedBy", "ProviderServiceMapID", "FacilityID", "ServicePointID",
							"ServiceLine",
					"DeviceID", "CallID", "CapturedAt", "ServerReceivedAt",
							"CaptureTimeFlagged",
					"SyncStatus", "ProjectID", "ConfigVersion", "RequestKey", "RequestHash",
					"WithdrawalReason", "WithdrawalRemarks"),
			ConsentPurpose.class, List.of("cm_consent_purpose", "ConsentPurposeID", "ConsentID",
					"BeneficiaryRegID", "PurposeCode", "PurposeVersion", "Decision", "Status", "VersionNo",
							"IsCurrent",
					"ValidUntil", "CurrentKey"),
			ConsentEvidence.class, List.of("cm_consent_evidence", "EvidenceID", "ConsentID", "Type",
					"FileRef",
					"SHA256", "ContentType", "SizeBytes", "DurationSec", "WitnessName",
							"WitnessRelationship",
					"OTPStatus", "MaskedPhone", "CallID", "UploadedBy", "RequestKey",
							"RequestHash",
					"CreatedAt", "DeclarationText", "DeclarationWording",
							"DeclarationAppDefault", "AudioType", "PlaybackStartedAt", "PlaybackEndedAt", "PlayedToEnd",
							"FilePushed", "FilePushedDate", "FilePushFailureReason"),
			GuardianLink.class, List.of("cm_guardian_link", "GuardianLinkID", "ConsentID",
					"BeneficiaryRegID",
					"GuardianType", "GuardianName", "GuardianPhone", "Relationship",
							"VerificationMethod",
					"VerifiedAt", "FollowUpRequired", "ValidUntil"),
			AuditLogEntry.class, List.of("cm_audit_log", "ID", "Action", "ConsentID", "BeneficiaryRegID",
					"Purpose", "Status", "Initiator", "SourceIP", "CreatedAt", "PrevHash",
							"EntryHash"),
			AccessGrant.class, List.of("cm_access_grant", "GrantID", "BeneficiaryRegID", "GrantType",
					"GranteeUserID", "GranteeName", "GranteeFacilityID", "Purposes", "Reason",
							"Days", "Status",
					"ValidUntil", "ApprovedAt", "ApprovedBy", "ApprovalMaskedPhone",
							"RevokedAt", "ReviewedBy",
					"RevokeReason", "RequestedBy", "RequestKey", "RequestHash"));

	private static final Set<Class<?>> APPEND_ONLY = Set.of(Consent.class, ConsentPurpose.class,
			AuditLogEntry.class);

	@Test
	void everyEntityMapsExactlyTheMigrationColumns() {
		EXPECTED.forEach((entity, expected) -> {
			assertThat(entity.getAnnotation(Table.class).name()).as(entity.getSimpleName())
					.isEqualTo(expected.get(0));
			Set<String> want = new TreeSet<>(expected.subList(1, expected.size()));
			want.addAll(AUDIT);
			assertThat(columns(entity)).as(entity.getSimpleName()).isEqualTo(want);
		});
	}

	@Test
	void notificationMapsTheV35ColumnsWithoutAMaskedPhone() {
		Set<String> want = new TreeSet<>(List.of("NotificationID", "ConsentID", "Channel", "Phone", "Status",
				"AttemptedAt"));
		want.addAll(AUDIT);
		assertThat(ConsentNotification.class.getAnnotation(Table.class).name())
				.isEqualTo("cm_consent_notification");
		assertThat(columns(ConsentNotification.class)).isEqualTo(want);
	}

	@Test
	void noticeRequestMapsTheV36Columns() {
		Set<String> want = new TreeSet<>(List.of("RequestID", "ActorUserID", "RequestKey", "RequestHash",
				"Action", "NoticeVersionID"));
		want.addAll(AUDIT);
		assertThat(NoticeRequest.class.getAnnotation(Table.class).name()).isEqualTo("cm_notice_request");
		assertThat(columns(NoticeRequest.class)).isEqualTo(want);
		assertThat(NoticeRequestAction.values()).containsExactly(NoticeRequestAction.DRAFT,
				NoticeRequestAction.PUBLISH);
	}

	@Test
	void legacyTablesMapTheV37Columns() {
		Set<String> batch = new TreeSet<>(List.of("BatchID", "FileName", "ServiceProviderID", "Status",
				"Total",
				"Valid", "Imported", "Skipped", "Failed", "UploadedByUserID", "UploadedBy",
						"UploadedAt",
				"ImportedBy", "ImportedAt", "ExpiresAt", "RequestKey", "RequestHash",
						"ImportRequestKey",
				"ImportRequestHash"));
		batch.addAll(AUDIT);
		assertThat(LegacyBatch.class.getAnnotation(Table.class).name()).isEqualTo("cm_legacy_batch");
		assertThat(columns(LegacyBatch.class)).isEqualTo(batch);
		Set<String> row = new TreeSet<>(List.of("RowID", "BatchID", "RowNo", "BeneficiaryID",
				"BeneficiaryRegID", "ConsentDate", "Purposes", "LanguageCode", "Mode",
						"RepresentativeName",
				"RepresentativeRelationship", "Remarks", "Status", "Reasons", "ConsentID"));
		row.addAll(AUDIT);
		assertThat(LegacyRow.class.getAnnotation(Table.class).name()).isEqualTo("cm_legacy_row");
		assertThat(columns(LegacyRow.class)).isEqualTo(row);
		assertThat(LegacyBatchStatus.values()).containsExactly(LegacyBatchStatus.CHECKED,
				LegacyBatchStatus.IMPORTED);
		assertThat(LegacyRowStatus.values()).containsExactly(LegacyRowStatus.VALID, LegacyRowStatus.ERROR,
				LegacyRowStatus.IMPORTED, LegacyRowStatus.SKIPPED);
	}

	@Test
	void legacyRowNeverPrintsTheRepresentativeOrRemarks() {
		LegacyRow row = new LegacyRow();
		row.setRowId(5L);
		row.setRowNo(2);
		row.setStatus(LegacyRowStatus.VALID);
		row.setRepresentativeNameEncrypted("enc-name");
		row.setRemarksEncrypted("enc-remarks");
		row.setBeneficiaryId("100245678901");
		assertThat(row).hasToString("LegacyRow[rowId=5, rowNo=2, status=VALID]");
	}

	@Test
	void languageTablesMapTheV46Columns() {
		Set<String> language = new TreeSet<>(List.of("LanguageID", "LanguageCode", "LanguageName", "NativeName",
				"Script", "TextDirection", "IsMandatory", "DisplayRank", "IsActive"));
		language.addAll(AUDIT);
		assertThat(Language.class.getAnnotation(Table.class).name()).isEqualTo("cm_language");
		assertThat(columns(Language.class)).isEqualTo(language);
		Set<String> purpose = new TreeSet<>(List.of("PurposeTranslationID", "PurposeID", "PurposeCode",
				"LanguageCode", "Name", "Description"));
		purpose.addAll(AUDIT);
		assertThat(PurposeTranslation.class.getAnnotation(Table.class).name()).isEqualTo("cm_purpose_translation");
		assertThat(columns(PurposeTranslation.class)).isEqualTo(purpose);
		assertThat(AuditColumns.class).isAssignableFrom(Language.class).isAssignableFrom(PurposeTranslation.class);
	}

	@Test
	void rightsRequestMapsTheV46Columns() {
		Set<String> want = new TreeSet<>(List.of("RightsRequestID", "ReferenceNo", "RequestType", "SourceKey",
				"BeneficiaryRegID", "ConsentID", "PurposeCodes", "Channel", "ServiceLine", "ProviderServiceMapID",
				"FacilityID", "RequestedBy", "RemarksEncrypted", "Status", "RaisedAt", "DueAt", "Decision",
				"LegalReason", "DecisionNoteEncrypted", "DecidedBy", "DecidedAt", "CompletionNoteEncrypted",
				"CompletedBy", "CompletedAt"));
		want.addAll(AUDIT);
		assertThat(com.iemr.consent.data.rights.RightsRequest.class.getAnnotation(Table.class).name())
				.isEqualTo("cm_rights_request");
		assertThat(columns(com.iemr.consent.data.rights.RightsRequest.class)).isEqualTo(want);
	}

	@Test
	void appendOnlyTablesExtendAuditColumns() {
		for (Class<?> entity : APPEND_ONLY) {
			assertThat(AuditColumns.class.isAssignableFrom(entity)).as(entity.getSimpleName()).isTrue();
		}
	}

	@Test
	void syncOwnedColumnsAndDatesAreReadOnly() {
		Set<String> readOnly = new TreeSet<>(List.of("VanSerialNo", "SyncedBy", "SyncedDate", "CreatedDate",
				"LastModDate"));
		Set<String> found = new TreeSet<>();
		for (Field field : AuditColumns.class.getDeclaredFields()) {
			Column column = field.getAnnotation(Column.class);
			if (column != null && readOnly.contains(column.name())) {
				assertThat(column.insertable()).as(column.name()).isFalse();
				assertThat(column.updatable()).as(column.name()).isFalse();
				found.add(column.name());
			}
		}
		assertThat(found).isEqualTo(readOnly);
		assertThat(AuditColumns.SYSTEM_USER).isEqualTo("consent-system");
	}

	@Test
	void vanColumnsAreStampedOnInsertAndProcessedIsResetOnUpdate() throws NoSuchFieldException {
		for (String name : List.of("vanId", "vehicalNo", "parkingPlaceId")) {
			Column column = AuditColumns.class.getDeclaredField(name).getAnnotation(Column.class);
			assertThat(column.insertable()).as(name).isTrue();
			assertThat(column.updatable()).as(name).isFalse();
		}
		Column processed = AuditColumns.class.getDeclaredField("processed").getAnnotation(Column.class);
		assertThat(processed.insertable()).isFalse();
		assertThat(processed.updatable()).isTrue();
		assertThat(AuditColumns.class.getAnnotation(EntityListeners.class).value())
				.containsExactly(AuditColumnsListener.class);
	}

	@Test
	void accessGrantStoresPurposesSortedAndUnique() {
		AccessGrant grant = new AccessGrant();
		grant.setGrantId("g-1");
		grant.setPurposeList(List.of("P-REM", "P-FAM", "P-REM"));
		assertThat(grant.getPurposes()).isEqualTo("P-FAM,P-REM");
		assertThat(grant.purposeList()).containsExactly("P-FAM", "P-REM");
		assertThat(grant).hasToString("AccessGrant[grantId=g-1, status=null]");
	}

	@Test
	void evidenceTypesKnowWhichAreFilesAndUploadable() {
		assertThat(EvidenceType.VOICE_CLIP.isFile()).isTrue();
		assertThat(EvidenceType.WITNESS.isFile()).isFalse();
		assertThat(EvidenceType.DECLARATION.isFile()).isFalse();
		assertThat(EvidenceType.PATIENT_PHOTO.isFile()).isTrue();
		assertThat(EvidenceType.VOICE_CLIP.isUploadable()).isTrue();
		assertThat(EvidenceType.SIGNED_FORM_PHOTO.isUploadable()).isTrue();
		assertThat(EvidenceType.PATIENT_PHOTO.isUploadable()).isFalse();
		assertThat(EvidenceType.DECLARATION.isUploadable()).isFalse();
		assertThat(new NoticePurposeId(1L, "P-REG")).isEqualTo(new NoticePurposeId(1L, "P-REG"));
	}

	private static Set<String> columns(Class<?> entity) {
		Set<String> names = new TreeSet<>();
		List<Field> fields = new ArrayList<>();
		for (Class<?> type = entity; type != Object.class; type = type.getSuperclass()) {
			fields.addAll(List.of(type.getDeclaredFields()));
		}
		for (Field field : fields) {
			Column column = field.getAnnotation(Column.class);
			if (column != null) {
				names.add(column.name());
			}
		}
		return names;
	}
}
