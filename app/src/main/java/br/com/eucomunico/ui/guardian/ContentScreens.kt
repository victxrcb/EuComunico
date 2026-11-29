package br.com.eucomunico.ui.guardian

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.eucomunico.R
import br.com.eucomunico.data.ImageStorage
import br.com.eucomunico.data.SeedContent
import br.com.eucomunico.domain.model.Category
import br.com.eucomunico.domain.model.CommunicationCard
import br.com.eucomunico.domain.model.SemanticType
import br.com.eucomunico.ui.components.BigButton
import br.com.eucomunico.ui.components.CardImage
import br.com.eucomunico.ui.components.ConfirmDialog
import br.com.eucomunico.ui.components.PictogramCatalog
import br.com.eucomunico.ui.theme.AppColors

private const val NAME_LIMIT = 40

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoriesScreen(
    viewModel: ContentViewModel,
    onOpenCards: (String) -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var creating by rememberSaveable { mutableStateOf(false) }
    var deletingId by rememberSaveable { mutableStateOf<String?>(null) }

    GuardianScaffold("Categorias e cartões", onBack) {
        BigButton(
            "Nova categoria",
            { creating = true },
            icon = R.drawable.ic_adicionar,
            modifier = Modifier.testTag("new-category"),
        )
        state.categories.forEachIndexed { index, category ->
            val count = state.cards.count { it.categoryId == category.id }
            SectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CardImage(category.icon, Modifier.size(64.dp))
                    Column(
                        Modifier
                            .weight(1f)
                            .semantics(mergeDescendants = true) {},
                    ) {
                        Text(category.name, style = MaterialTheme.typography.titleLarge)
                        Text(if (count == 1) "1 cartão" else "$count cartões")
                    }
                }
                LabeledSwitch(
                    title = "Mostrar para a criança",
                    checked = category.enabled,
                    onChange = { viewModel.updateCategory(category.copy(enabled = it)) },
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BigButton(
                        "Cartões",
                        { onOpenCards(category.id) },
                        icon = R.drawable.ic_editar,
                        description = "Editar cartões de ${category.name}",
                        modifier = Modifier.testTag("cards-of-${category.id}"),
                    )
                    SecondaryButton(
                        "Renomear",
                        { editingId = category.id },
                        description = "Renomear ${category.name}",
                    )
                    SecondaryButton(
                        "Subir",
                        { viewModel.moveCategory(category.id, -1) },
                        icon = R.drawable.ic_subir,
                        enabled = index > 0,
                        description = "Subir ${category.name}",
                    )
                    SecondaryButton(
                        "Descer",
                        { viewModel.moveCategory(category.id, +1) },
                        icon = R.drawable.ic_descer,
                        enabled = index < state.categories.lastIndex,
                        description = "Descer ${category.name}",
                    )
                    if (!category.isBuiltIn) {
                        BigButton(
                            "Excluir",
                            { deletingId = category.id },
                            icon = R.drawable.ic_limpar,
                            colors = dangerColors(),
                            description = "Excluir ${category.name}",
                        )
                    }
                }
            }
        }
    }

    if (creating) {
        CategoryDialog(
            title = "Nova categoria",
            initialName = "",
            initialIcon = "pic:estrela",
            onSave = { name, icon ->
                viewModel.addCategory(name, icon)
                creating = false
            },
            onDismiss = { creating = false },
        )
    }
    state.categories.firstOrNull { it.id == editingId }?.let { category: Category ->
        CategoryDialog(
            title = "Renomear categoria",
            initialName = category.name,
            initialIcon = category.icon,
            onSave = { name, icon ->
                viewModel.updateCategory(category.copy(name = name, icon = icon))
                editingId = null
            },
            onDismiss = { editingId = null },
        )
    }
    state.categories.firstOrNull { it.id == deletingId }?.let { category ->
        ConfirmDialog(
            title = "Excluir ${category.name}?",
            message = "A categoria, os cartões criados nela e suas fotografias serão apagados.",
            confirmText = "Excluir",
            dismissText = "Manter",
            onConfirm = {
                viewModel.deleteCategory(category.id)
                deletingId = null
            },
            onDismiss = { deletingId = null },
        )
    }
}

@Composable
private fun CategoryDialog(
    title: String,
    initialName: String,
    initialIcon: String,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var icon by rememberSaveable { mutableStateOf(initialIcon) }
    var picking by rememberSaveable { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(NAME_LIMIT) },
                    label = { Text("Nome da categoria") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("category-name"),
                )
                CardImage(icon, Modifier.size(80.dp))
                SecondaryButton("Escolher pictograma", { picking = true })
            }
        },
        confirmButton = {
            BigButton(
                "Salvar",
                { onSave(name, icon) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("category-save"),
            )
        },
        dismissButton = { SecondaryButton("Cancelar", onDismiss) },
    )
    if (picking) {
        PictogramDialog(
            onPick = {
                icon = it
                picking = false
            },
            onDismiss = { picking = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PictogramDialog(onPick: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Escolher pictograma") },
        text = {
            FlowRow(
                Modifier.verticalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PictogramCatalog.all.forEach { pictogram ->
                    Surface(
                        onClick = { onPick("pic:${pictogram.key}") },
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(2.dp, AppColors.Ink),
                        modifier = Modifier.testTag("pictogram-${pictogram.key}"),
                    ) {
                        Column(
                            Modifier.width(104.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            CardImage("pic:${pictogram.key}", Modifier.size(72.dp))
                            Text(
                                pictogram.description,
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { BigButton("Fechar", onDismiss) },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardsScreen(
    viewModel: ContentViewModel,
    categoryId: String,
    onEdit: (String) -> Unit,
    onNew: () -> Unit,
    onBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var deletingId by rememberSaveable { mutableStateOf<String?>(null) }
    val category = state.categories.firstOrNull { it.id == categoryId }
    val cards = state.cards.filter { it.categoryId == categoryId }

    GuardianScaffold(category?.name?.let { "Cartões de $it" } ?: "Cartões", onBack) {
        BigButton(
            "Novo cartão",
            onNew,
            icon = R.drawable.ic_adicionar,
            modifier = Modifier.testTag("new-card"),
        )
        cards.forEachIndexed { index, card: CommunicationCard ->
            SectionCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CardImage(card.imageReference, Modifier.size(72.dp))
                    Column(
                        Modifier
                            .weight(1f)
                            .semantics(mergeDescendants = true) {},
                    ) {
                        Text(card.label, style = MaterialTheme.typography.titleLarge)
                        Text("Falado como: ${card.spokenText}")
                    }
                }
                LabeledSwitch(
                    title = "Mostrar para a criança",
                    checked = card.enabled,
                    onChange = { viewModel.setCardEnabled(card, it) },
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BigButton(
                        "Editar",
                        { onEdit(card.id) },
                        icon = R.drawable.ic_editar,
                        description = "Editar ${card.label}",
                        modifier = Modifier.testTag("edit-${card.id}"),
                    )
                    SecondaryButton(
                        "Subir",
                        { viewModel.moveCard(card.id, -1) },
                        icon = R.drawable.ic_subir,
                        enabled = index > 0,
                        description = "Subir ${card.label}",
                    )
                    SecondaryButton(
                        "Descer",
                        { viewModel.moveCard(card.id, +1) },
                        icon = R.drawable.ic_descer,
                        enabled = index < cards.lastIndex,
                        description = "Descer ${card.label}",
                    )
                    if (!card.isBuiltIn) {
                        BigButton(
                            "Excluir",
                            { deletingId = card.id },
                            icon = R.drawable.ic_limpar,
                            colors = dangerColors(),
                            description = "Excluir ${card.label}",
                        )
                    }
                }
            }
        }
    }

    cards.firstOrNull { it.id == deletingId }?.let { card ->
        ConfirmDialog(
            title = "Excluir ${card.label}?",
            message = "O cartão e a fotografia dele serão apagados.",
            confirmText = "Excluir",
            dismissText = "Manter",
            onConfirm = {
                viewModel.deleteCard(card.id)
                deletingId = null
            },
            onDismiss = { deletingId = null },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardEditorScreen(viewModel: CardEditorViewModel, onClose: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var picking by rememberSaveable { mutableStateOf(false) }
    var choosingType by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    // O Photo Picker entrega só a foto escolhida, sem pedir permissão de armazenamento.
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) viewModel.importPhoto(uri) }

    LaunchedEffect(state.finished) { if (state.finished) onClose() }

    val draft = state.draft
    GuardianScaffold(if (draft?.isNew != false) "Novo cartão" else "Editar cartão", onClose) {
        if (draft == null) {
            CircularProgressIndicator()
            return@GuardianScaffold
        }
        val original = SeedContent.cards.firstOrNull { it.id == draft.id }?.imageReference
        val hasPhoto = draft.imageReference.startsWith(ImageStorage.PREFIX)

        SectionCard("Palavra") {
            OutlinedTextField(
                value = draft.label,
                onValueChange = { text -> viewModel.edit { it.copy(label = text.take(NAME_LIMIT)) } },
                label = { Text("Palavra mostrada") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card-label"),
            )
            OutlinedTextField(
                value = draft.spokenText,
                onValueChange = { text -> viewModel.edit { it.copy(spokenText = text.take(120)) } },
                label = { Text("Texto falado pela voz") },
                supportingText = { Text("Se ficar vazio, a voz fala a palavra mostrada.") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card-spoken"),
            )
            SecondaryButton("Ouvir", viewModel::testSpeech, icon = R.drawable.ic_falar)
        }

        SectionCard("Imagem") {
            CardImage(
                draft.imageReference,
                Modifier
                    .size(160.dp)
                    .testTag(if (hasPhoto) "editor-photo" else "editor-pictogram"),
                description = if (hasPhoto) "Fotografia do cartão" else "Pictograma do cartão",
            )
            if (state.importing) CircularProgressIndicator()
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BigButton(
                    "Adicionar fotografia",
                    {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    icon = R.drawable.ic_foto,
                    enabled = !state.importing,
                    modifier = Modifier.testTag("add-photo"),
                )
                SecondaryButton("Escolher pictograma", { picking = true })
                if (hasPhoto) {
                    BigButton(
                        "Remover fotografia",
                        { viewModel.removePhoto(original) },
                        icon = R.drawable.ic_limpar,
                        colors = dangerColors(),
                        modifier = Modifier.testTag("remove-photo"),
                    )
                }
            }
        }

        SectionCard("Organização") {
            LabeledSwitch(
                title = "Mostrar para a criança",
                checked = draft.enabled,
                onChange = { value -> viewModel.edit { it.copy(enabled = value) } },
            )
            if (!draft.isBuiltIn) {
                Text("Categoria", style = MaterialTheme.typography.titleMedium)
                RadioGroup(
                    options = state.categories.map { it.id },
                    selected = draft.categoryId,
                    label = { id -> state.categories.firstOrNull { it.id == id }?.name.orEmpty() },
                    onSelect = { id -> viewModel.edit { it.copy(categoryId = id) } },
                )
                Text("Tipo de palavra", style = MaterialTheme.typography.titleMedium)
                Text(
                    "O tipo é usado para decidir se o aplicativo pode sugerir “quero” ou “com”. " +
                        "Em caso de dúvida, deixe “Outra palavra”.",
                )
                SecondaryButton(
                    draft.semanticType.displayName,
                    { choosingType = true },
                    description = "Tipo de palavra: ${draft.semanticType.displayName}. Alterar",
                )
            }
        }

        state.message?.let {
            Text(
                it,
                color = AppColors.Red,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BigButton(
                "Salvar",
                viewModel::save,
                icon = R.drawable.ic_confirmar,
                enabled = !state.importing,
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.Green),
                modifier = Modifier.testTag("card-save"),
            )
            SecondaryButton("Cancelar", onClose)
            if (!draft.isNew && !draft.isBuiltIn) {
                BigButton("Excluir cartão", { confirmDelete = true }, colors = dangerColors())
            }
        }
    }

    if (picking) {
        PictogramDialog(
            onPick = { reference ->
                viewModel.edit { it.copy(imageReference = reference) }
                picking = false
            },
            onDismiss = { picking = false },
        )
    }
    if (choosingType) {
        AlertDialog(
            onDismissRequest = { choosingType = false },
            title = { Text("Tipo de palavra") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    RadioGroup(
                        options = SemanticType.entries.toList(),
                        selected = draft?.semanticType ?: SemanticType.OTHER,
                        label = { it.displayName },
                        onSelect = { type ->
                            viewModel.edit { it.copy(semanticType = type) }
                            choosingType = false
                        },
                    )
                }
            },
            confirmButton = { BigButton("Fechar", { choosingType = false }) },
        )
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = "Excluir este cartão?",
            message = "O cartão e a fotografia dele serão apagados.",
            confirmText = "Excluir",
            dismissText = "Manter",
            onConfirm = {
                confirmDelete = false
                viewModel.delete()
            },
            onDismiss = { confirmDelete = false },
        )
    }
}
