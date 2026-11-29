package org.fasolauncher.app.feature.settings

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import org.fasolauncher.app.R
import org.fasolauncher.app.core.designsystem.FasoColors
import org.fasolauncher.app.core.designsystem.FasoTheme

/** Activité de bienvenue et de réglages (socle de la phase 0, complétée en phase 1). */
class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FasoTheme {
                Column(
                    Modifier.fillMaxSize().background(FasoColors.DeepGreen).padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Image(painterResource(R.drawable.logo_faso), contentDescription = stringResource(R.string.app_name), modifier = Modifier.size(120.dp))
                    Text(stringResource(R.string.app_name), color = FasoColors.White, style = MaterialTheme.typography.headlineLarge)
                    Text(stringResource(R.string.app_tagline), color = FasoColors.Gold, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}
