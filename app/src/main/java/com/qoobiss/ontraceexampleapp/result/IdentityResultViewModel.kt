package com.qoobiss.ontraceexampleapp.result

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.qoobiss.ontraceexampleapp.result.model.ValidationResponse
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class IdentityResultViewModel(
	private val requestId: String,
	private val repository: IdentityResultRepository,
) {
	var validationResponse: ValidationResponse? by mutableStateOf(null)
		private set

	var errorMessage: String? by mutableStateOf(null)
		private set

	private var timerJob: Job? = null

	fun startTimer() {
		timerJob?.cancel()
		timerJob = CoroutineScope(Dispatchers.IO).launch {
			while (isActive) {
				var failureMessage: String? = null
				val response = runCatching { repository.fetchResult(requestId) }
					.onFailure { failureMessage = it.message }
					.getOrNull()

				if (response != null) {
					withContext(Dispatchers.Main) {
						validationResponse = response
						errorMessage = null
					}
					val status = response.orderStatus.orEmpty()
					if (status == "Processed" || status == "Incomplete") {
						break
					}
				} else if (failureMessage != null) {
					withContext(Dispatchers.Main) {
						errorMessage = failureMessage
					}
				}

				delay(2000L)
			}
		}
	}

	fun stopTimer() {
		timerJob?.cancel()
		timerJob = null
	}
}
