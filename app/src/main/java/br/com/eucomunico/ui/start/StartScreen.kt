package br.com.eucomunico.ui.start

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.eucomunico.R
import br.com.eucomunico.ui.components.BigButton
import br.com.eucomunico.ui.theme.AppColors

/** Apresentação mostrada no primeiro acesso. Só fecha pelo botão. */
@Composable
fun WelcomeDialog(onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = {},
        title = { Text("Boas-vindas ao Eu Comunico!") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "Aqui a criança escolhe cartões com desenho e palavra, e o aplicativo " +
                        "fala em português, sem precisar de internet.",
                )
                Text(
                    "Em “Área do responsável” você ajusta os cartões, a voz e o perfil da " +
                        "criança.",
                )
                Text(
                    "É uma ferramenta complementar de comunicação. Não substitui o " +
                        "acompanhamento profissional.",
                )
            }
        },
        confirmButton = {
            BigButton("Entendi", onClose, modifier = Modifier.testTag("welcome-close"))
        },
        modifier = Modifier.testTag("welcome-dialog"),
    )
}

@Composable
fun StartScreen(onStart: () -> Unit, onGuardianArea: () -> Unit) {
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
    ) {
        val available = maxHeight
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .heightIn(min = available)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Image(
                painterResource(R.drawable.logo),
                contentDescription = null,
                modifier = Modifier.size((available * 0.22f).coerceIn(92.dp, 184.dp)),
            )
            Spacer(Modifier.height(16.dp))
            Text(
                "Eu Comunico",
                style = MaterialTheme.typography.displayLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                "Escolha os cartões e mostre o que você quer dizer.",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
            BigButton(
                "COMEÇAR",
                onStart,
                modifier = Modifier
                    .widthIn(min = 340.dp, max = 520.dp)
                    .testTag("start-button"),
                minHeight = 84.dp,
                style = MaterialTheme.typography.headlineLarge,
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Blue),
            )
            Spacer(Modifier.height(32.dp))
            BigButton(
                "Área do responsável",
                onGuardianArea,
                icon = R.drawable.ic_responsavel,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.Transparent,
                    contentColor = AppColors.Ink,
                ),
                border = BorderStroke(1.dp, AppColors.Divider),
                modifier = Modifier.testTag("guardian-button"),
            )
        }
    }
}
