package com.qoobiss.ontraceexampleapp.result.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonNames

/**
 * Decoded body for `GET validation/identity/result?orderId=…` (report v2.1).
 * Mirrors iOS `ResultLightResponse`.
 *
 * Interim processing payloads may still use PascalCase (`Order` / `Status` = `Running`);
 * [JsonNames] accepts those alongside camelCase v2.1 keys.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class ValidationResponse(
    @JsonNames("Report")
    val report: ResultReport? = null,
    @JsonNames("Order")
    val order: ResultOrder? = null,
    @JsonNames("Session")
    val session: ResultSession? = null,
    @JsonNames("Outcome")
    val outcome: ResultOutcome? = null,
    @JsonNames("Checks")
    val checks: List<ResultCheck>? = null,
    @JsonNames("Subject")
    val subject: ResultSubject? = null,
    @JsonNames("Document")
    val document: ResultDocument? = null,
    @JsonNames("Risk")
    val risk: ResultRisk? = null,
    @JsonNames("Artifacts")
    val artifacts: List<ResultArtifact>? = null,
) {
    val orderStatus: String? get() = order?.status

    val overallOutcome: String? get() = outcome?.overall

    fun artifact(named: String): ResultArtifact? =
        artifacts?.firstOrNull { it.name == named }

    val failedCheckNames: List<String>
        get() = checks.orEmpty().mapNotNull { check ->
            check.checkName?.takeIf { check.status == "failed" }
        }

    /** Risk flags that are neither `clear` nor `not_evaluated`. */
    val raisedRiskFlagNames: List<String>
        get() = risk?.flags.orEmpty().mapNotNull { flag ->
            val name = flag.flagName ?: return@mapNotNull null
            val status = flag.status ?: return@mapNotNull null
            if (status == "clear" || status == "not_evaluated") null else name
        }

    val failedImageQualityEntries: List<FailedImageQuality>
        get() {
            val entries = mutableListOf<FailedImageQuality>()
            for (page in document?.pages.orEmpty()) {
                val side = page.side ?: "page"
                for (iq in page.imageQuality.orEmpty()) {
                    val type = iq.type ?: continue
                    val value = iq.value ?: continue
                    if (value != "clear" && value != "not_evaluated") {
                        entries += FailedImageQuality(side = side, type = type, value = value)
                    }
                }
            }
            return entries
        }
}

data class FailedImageQuality(
    val side: String,
    val type: String,
    val value: String,
)

@Serializable
data class ResultReport(
    val version: String? = null,
    val generatedAt: String? = null,
    val hash: String? = null,
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class ResultOrder(
    @JsonNames("Id")
    val id: String? = null,
    @JsonNames("Status")
    val status: String? = null,
    @JsonNames("Client")
    val client: String? = null,
)

@Serializable
data class ResultSession(
    val startedAt: String? = null,
    val endedAt: String? = null,
    val sessionUserId: String? = null,
    val otp: ResultOTP? = null,
)

@Serializable
data class ResultOTP(
    val code: String? = null,
)

@Serializable
data class ResultOutcome(
    val overall: String? = null,
    val document: String? = null,
)

@Serializable
data class ResultCheck(
    val checkName: String? = null,
    val status: String? = null,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val score: Double? = null,
    val pipelines: List<ResultCheckPipeline>? = null,
)

@Serializable
data class ResultCheckPipeline(
    val capture: String? = null,
    val pipeline: String? = null,
    val calibration: String? = null,
    val status: String? = null,
    @Serializable(with = FlexibleDoubleSerializer::class)
    val score: Double? = null,
)

@Serializable
data class ResultSubject(
    val name: ResultPersonName? = null,
    val dateOfBirth: String? = null,
    val placeOfBirth: String? = null,
    @Serializable(with = FlexibleIntSerializer::class)
    val age: Int? = null,
    val sex: String? = null,
    val nationality: ResultCountryCode? = null,
    val nationalId: ResultNationalId? = null,
    val address: ResultAddress? = null,
)

@Serializable
data class ResultPersonName(
    val surname: String? = null,
    val givenNames: String? = null,
    val full: String? = null,
    val surnameLocal: String? = null,
    val givenNamesLocal: String? = null,
    val fullLocal: String? = null,
    val sources: ResultNameSources? = null,
)

@Serializable
data class ResultNameSources(
    val mrz: ResultNameParts? = null,
    val visual: ResultNameParts? = null,
)

@Serializable
data class ResultNameParts(
    val surname: String? = null,
    val givenNames: String? = null,
    val full: String? = null,
)

@Serializable
data class ResultCountryCode(
    val name: String? = null,
    val alpha3: String? = null,
    val numeric: String? = null,
)

@Serializable
data class ResultNationalId(
    val value: String? = null,
)

@Serializable
data class ResultAddress(
    val full: String? = null,
    val districtName: String? = null,
    val cityName: String? = null,
    val streetName: String? = null,
    val streetNo: String? = null,
    val flatNo: String? = null,
    val stairNo: String? = null,
    val floorNo: String? = null,
    val apartmentNo: String? = null,
)

@Serializable
data class ResultDocument(
    val category: String? = null,
    val type: ResultDocumentType? = null,
    val classCode: String? = null,
    val template: ResultDocumentTemplate? = null,
    val number: ResultDocumentNumber? = null,
    val issuingState: ResultCountryCode? = null,
    val authority: String? = null,
    val locale: ResultLocale? = null,
    val validity: ResultDocumentValidity? = null,
    val chip: ResultDocumentChip? = null,
    val mrz: ResultMRZ? = null,
    val pages: List<ResultDocumentPage>? = null,
)

@Serializable
data class ResultDocumentType(
    val code: String? = null,
    val raw: String? = null,
)

@Serializable
data class ResultDocumentTemplate(
    val name: String? = null,
)

@Serializable
data class ResultDocumentNumber(
    val full: String? = null,
    val series: String? = null,
    val serial: String? = null,
    val checkDigit: String? = null,
)

@Serializable
data class ResultLocale(
    val name: String? = null,
)

@Serializable
data class ResultDocumentValidity(
    val issueDate: String? = null,
    val expiryDate: String? = null,
    @Serializable(with = FlexibleIntSerializer::class)
    val monthsRemaining: Int? = null,
    @Serializable(with = FlexibleIntSerializer::class)
    val yearsSinceIssue: Int? = null,
    @Serializable(with = FlexibleIntSerializer::class)
    val subjectAgeAtIssue: Int? = null,
)

@Serializable
data class ResultDocumentChip(
    val cardAccessNumber: String? = null,
)

@Serializable
data class ResultMRZ(
    val raw: String? = null,
    val lines: List<String>? = null,
    val checkDigits: ResultMRZCheckDigits? = null,
)

@Serializable
data class ResultMRZCheckDigits(
    val documentNumber: String? = null,
    val dateOfBirth: String? = null,
    val expiryDate: String? = null,
    val personalNumber: String? = null,
    val composite: String? = null,
)

@Serializable
data class ResultDocumentPage(
    @Serializable(with = FlexibleIntSerializer::class)
    val index: Int? = null,
    val side: String? = null,
    val rawName: String? = null,
    val categoryRaw: String? = null,
    @Serializable(with = FlexibleBooleanSerializer::class)
    val deprecated: Boolean? = null,
    @Serializable(with = FlexibleBooleanSerializer::class)
    val hasMrz: Boolean? = null,
    @Serializable(with = FlexibleBooleanSerializer::class)
    val liveness: Boolean? = null,
    val authenticityChecks: List<ResultAuthenticityCheck>? = null,
    val imageQuality: List<ResultImageQuality>? = null,
)

@Serializable
data class ResultAuthenticityCheck(
    @Serializable(with = FlexibleIntSerializer::class)
    val similarity: Int? = null,
    val referenceArtifactId: String? = null,
    val imageArtifactId: String? = null,
)

@Serializable
data class ResultImageQuality(
    val type: String? = null,
    val value: String? = null,
)

@Serializable
data class ResultRisk(
    val selfieEstimate: ResultAgeEstimate? = null,
    val documentPortraitEstimate: ResultAgeEstimate? = null,
    val flags: List<ResultRiskFlag>? = null,
)

@Serializable
data class ResultRiskFlag(
    val flagName: String? = null,
    val status: String? = null,
)

/**
 * Age band from risk estimates. Accepts `ageRange` (selfie) or `ageEstimate` (document portrait).
 */
@Serializable
data class ResultAgeEstimate(
    val ageRange: ResultAgeRange? = null,
    val ageEstimate: ResultAgeRange? = null,
) {
    val resolvedAgeRange: ResultAgeRange? get() = ageRange ?: ageEstimate
}

/** Inclusive age bounds. Prefers `low`/`high` (v2.1); falls back to legacy `min`/`max`. */
@Serializable
data class ResultAgeRange(
    @Serializable(with = FlexibleIntSerializer::class)
    val low: Int? = null,
    @Serializable(with = FlexibleIntSerializer::class)
    val high: Int? = null,
    @Serializable(with = FlexibleIntSerializer::class)
    val min: Int? = null,
    @Serializable(with = FlexibleIntSerializer::class)
    val max: Int? = null,
) {
    val resolvedLow: Int? get() = low ?: min
    val resolvedHigh: Int? get() = high ?: max
}

@Serializable
data class ResultArtifact(
    val id: String? = null,
    val name: String? = null,
    val sha256: String? = null,
    val mimeType: String? = null,
    @Serializable(with = FlexibleIntSerializer::class)
    val bytes: Int? = null,
    val inline: String? = null,
)
