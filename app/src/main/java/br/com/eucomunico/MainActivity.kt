package br.com.eucomunico

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import br.com.eucomunico.ui.AppRoot
import br.com.eucomunico.ui.theme.EuComunicoTheme

class MainActivity : ComponentActivity() {
    private val container: AppContainer
        get() = (application as EuComunicoApp).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // O aplicativo é sempre claro: hora e ícones do sistema ficam escuros, mesmo com o
        // tablet em modo escuro.
        val bars = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        setContent {
            EuComunicoTheme {
                AppRoot(container)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Inicia o mecanismo de voz ou procura vozes instaladas enquanto o app estava fora.
        container.speech.refresh()
    }

    override fun onStop() {
        if (!isChangingConfigurations) container.speech.stop()
        super.onStop()
    }

    override fun onDestroy() {
        if (isFinishing) container.speech.shutdown()
        super.onDestroy()
    }
}
