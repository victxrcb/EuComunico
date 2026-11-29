package br.com.eucomunico.ui.components

import android.graphics.Bitmap
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.eucomunico.R
import br.com.eucomunico.accessibility.MinTouchTarget
import br.com.eucomunico.accessibility.focusHighlight
import br.com.eucomunico.data.ImageStorage

val LocalImageStorage = staticCompositionLocalOf<ImageStorage> {
    error("ImageStorage não fornecido")
}

/**
 * Pictograma incluído no app ou fotografia privada. É decorativo para o leitor de tela
 * quando [description] é nulo, pois a palavra aparece ao lado.
 */
@Composable
fun CardImage(reference: String?, modifier: Modifier = Modifier, description: String? = null) {
    if (reference != null && reference.startsWith(ImageStorage.PREFIX)) {
        val storage = LocalImageStorage.current
        val bitmap by produceState<Bitmap?>(null, reference) { value = storage.load(reference) }
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = description,
                contentScale = ContentScale.Crop,
                modifier = modifier,
            )
        } else {
            Image(painterResource(R.drawable.ic_foto), description, modifier)
        }
    } else {
        val resource = reference?.removePrefix("pic:")?.let { PictogramCatalog.find(it)?.resId }
        Image(painterResource(resource ?: R.drawable.pic_pergunta), description, modifier)
    }
}

/**
 * Botão grande com ícone e palavra. O texto pode quebrar linha: a altura cresce com a fonte
 * ampliada em vez de cortar.
 */
@Composable
fun BigButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    border: BorderStroke? = null,
    minHeight: androidx.compose.ui.unit.Dp = MinTouchTarget,
    vertical: Boolean = false,
    style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.labelLarge,
    /** Descrição lida pelo leitor de tela quando o texto sozinho é ambíguo. */
    description: String? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
) {
    val interaction = remember { MutableInteractionSource() }
    val shape = MaterialTheme.shapes.medium
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        colors = colors,
        border = border,
        interactionSource = interaction,
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            focusedElevation = 0.dp,
            hoveredElevation = 0.dp,
            disabledElevation = 0.dp,
        ),
        contentPadding = contentPadding,
        modifier = modifier
            .defaultMinSize(minWidth = MinTouchTarget, minHeight = minHeight)
            .focusHighlight(interaction, shape)
            .then(
                if (description == null) Modifier
                else Modifier.semantics { contentDescription = description },
            ),
    ) {
        val content: @Composable () -> Unit = {
            if (icon != null) {
                Icon(painterResource(icon), contentDescription = null, Modifier.size(28.dp))
                Spacer(Modifier.size(8.dp))
            }
            Text(text, style = style, textAlign = TextAlign.Center)
        }
        if (vertical) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) { content() }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) { content() }
        }
    }
}

/** Confirmação com dois botões grandes. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Text(message, Modifier.verticalScroll(rememberScrollState()))
        },
        confirmButton = {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BigButton(
                    dismissText,
                    onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                )
                BigButton(
                    confirmText,
                    onConfirm,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                    ),
                )
            }
        },
    )
}
