package com.qoobiss.ontraceexampleapp

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.qoobiss.ontraceexampleapp.result.IdentityResultScreen
import com.qoobiss.ontraceexampleapp.ui.theme.OntraceExampleAppTheme
import com.qoobiss.ontracesdk.OntraceSDK

class MainActivity : ComponentActivity() {
	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		enableEdgeToEdge()
		OntraceSDK.EntryPoint(
			clientId = BuildConfig.ONTRACE_CLIENT_ID,
			clientSecret = BuildConfig.ONTRACE_CLIENT_SECRET,
			onMessage = { message ->
				Log.d(TAG, "onMessage from client $message")
			},
			onComplete = { result ->
				Log.d(TAG, "onComplete from client $result")
				setContent {
					OntraceExampleAppTheme {
						IdentityResultScreen(requestId = result.requestId)
					}
				}
			},
			activity = this,
		)
	}

	private companion object {
		const val TAG = "OntraceExample"
	}
}
