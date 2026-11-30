package my.edu.tarc.tarumtfoodorderingsystem

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.io.PrintWriter
import java.io.StringWriter
import kotlin.system.exitProcess

const val EXTRA_CRASH_TEXT = "extra_crash_text"

private const val MAX_CRASH_LENGTH = 20_000

class DebugCrashHandler(
    private val context: Context
) : Thread.UncaughtExceptionHandler {

    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        try {
            val trace = StringWriter().also {
                throwable.printStackTrace(PrintWriter(it))
            }.toString()

            val crashText = buildString {
                appendLine("Thread: ${thread.name}")
                appendLine("Type: ${throwable::class.java.name}")
                appendLine("Message: ${throwable.message}")
                appendLine()
                appendLine(trace)
            }.take(MAX_CRASH_LENGTH)

            val intent = Intent(context, MainActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
                )
                putExtra(EXTRA_CRASH_TEXT, crashText)
            }

            context.startActivity(intent)
        } catch (_: Throwable) {
            // Never let reporting hide the original crash.
        }

        android.os.Process.killProcess(android.os.Process.myPid())
        exitProcess(10)
    }
}

class TARFood : Application() {

    override fun onCreate() {
        super.onCreate()

        Thread.setDefaultUncaughtExceptionHandler(
            DebugCrashHandler(applicationContext)
        )
    }
}

@androidx.compose.runtime.Composable
private fun CrashScreen(
    crashText: String,
    onRetry: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "App crash detected",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.error
            )

            SelectionContainer {
                Text(
                    text = crashText,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Button(onClick = onRetry) {
                Text("Retry")
            }
        }
    }
}