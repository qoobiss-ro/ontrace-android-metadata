package com.qoobiss.ontraceexampleapp.result

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.qoobiss.ontraceexampleapp.BuildConfig
import com.qoobiss.ontraceexampleapp.result.model.ValidationResponse

@Composable
fun IdentityResultScreen(requestId: String) {
	val viewModel = remember(requestId) {
		IdentityResultViewModel(
			requestId = requestId,
			repository = IdentityResultRepository(
				clientId = BuildConfig.ONTRACE_CLIENT_ID,
				clientSecret = BuildConfig.ONTRACE_CLIENT_SECRET,
				baseUrl = BuildConfig.ONTRACE_API_BASE_URL,
				decryptionKey = BuildConfig.ONTRACE_RESULT_DECRYPTION_KEY,
			),
		)
	}

	LaunchedEffect(requestId) {
		viewModel.startTimer()
	}
	DisposableEffect(viewModel) {
		onDispose { viewModel.stopTimer() }
	}

	val response = viewModel.validationResponse
	val orderStatus = response?.orderStatus.orEmpty()
	val isRunning = orderStatus == "Running" || orderStatus.equals("NotStarted", ignoreCase = true)

	Column(
		modifier = Modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(24.dp),
	) {
		Text(text = "Verification result", style = MaterialTheme.typography.headlineSmall)
		Text(
			text = "Request id: $requestId",
			style = MaterialTheme.typography.bodyMedium,
			modifier = Modifier.padding(top = 8.dp),
		)

		when {
			response == null && viewModel.errorMessage != null -> {
				Text(
					text = "Result error: ${viewModel.errorMessage}",
					color = MaterialTheme.colorScheme.error,
					modifier = Modifier.padding(top = 16.dp),
				)
			}
			response == null -> {
				Text(text = "Loading result…", modifier = Modifier.padding(top = 16.dp))
			}
			isRunning -> {
				Text(text = "Running…", modifier = Modifier.padding(top = 16.dp))
			}
			else -> {
				ResultSummary(response)
			}
		}
	}
}

@Composable
private fun ResultSummary(response: ValidationResponse) {
	Column(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
		SummaryLine("Order status", response.order?.status.orEmpty())
		SummaryLine("Overall", response.outcome?.overall ?: "Processing")
		SummaryLine("Document outcome", response.outcome?.document.orEmpty())

		val failedChecks = response.failedCheckNames
		if (failedChecks.isNotEmpty()) {
			SummaryLine("Failed checks", failedChecks.joinToString(", "))
		}
		val raisedFlags = response.raisedRiskFlagNames
		if (raisedFlags.isNotEmpty()) {
			SummaryLine("Risk flags", raisedFlags.joinToString(", "))
		}

		response.subject?.name?.full?.let { SummaryLine("Name", it) }
		response.subject?.dateOfBirth?.let { SummaryLine("Date of birth", it) }
		response.document?.number?.full?.let { SummaryLine("Document number", it) }
	}
}

@Composable
private fun SummaryLine(label: String, value: String) {
	Text(
		text = "$label: $value",
		style = MaterialTheme.typography.bodyLarge,
		modifier = Modifier.padding(top = 8.dp),
	)
}
