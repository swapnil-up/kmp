package org.example.kmp

import android.app.AlertDialog
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import org.example.kmp.timer.FlowTimerViewModel
import org.example.kmp.timer.TimerState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        AndroidContext.appContext = applicationContext

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    val vm = FlowTimerViewModel.currentViewModel
                    val isActive = vm?.state?.value != null && vm.state.value !is TimerState.Idle

                    AlertDialog.Builder(this@MainActivity)
                        .setTitle(if (isActive) "Exit workout?" else "Exit app?")
                        .setMessage(if (isActive) "Your progress will be lost." else "Are you sure?")
                        .setPositiveButton(if (isActive) "Exit" else "Exit") { _, _ ->
                            if (isActive) {
                                vm?.reset()
                            } else {
                                this@MainActivity.finish()
                            }
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                }
            }
        )

        setContent {
            App()
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}