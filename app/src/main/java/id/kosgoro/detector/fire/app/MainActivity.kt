package id.kosgoro.detector.fire.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import id.kosgoro.detector.fire.app.service.MqttService
import id.kosgoro.detector.fire.app.ui.dashboard.DashboardScreen
import id.kosgoro.detector.fire.app.ui.theme.FireDetectorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        MqttService.start(this)
        setContent {
            FireDetectorTheme {
                DashboardScreen()
            }
        }
    }
}
