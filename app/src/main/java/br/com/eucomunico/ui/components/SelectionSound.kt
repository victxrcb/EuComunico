package br.com.eucomunico.ui.components

import android.media.AudioAttributes
import android.media.SoundPool
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import br.com.eucomunico.R

/** Som curto de confirmação, opcional. Retorna a função que o toca. */
@Composable
fun rememberSelectionSound(enabled: Boolean): () -> Unit {
    if (!enabled) return {}
    val context = LocalContext.current.applicationContext
    val player = remember {
        val pool = SoundPool.Builder()
            .setMaxStreams(1)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
        pool to pool.load(context, R.raw.selecao, 1)
    }
    DisposableEffect(player) {
        onDispose { player.first.release() }
    }
    return { player.first.play(player.second, 0.7f, 0.7f, 1, 0, 1f) }
}
