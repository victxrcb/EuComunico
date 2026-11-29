package br.com.eucomunico.data

import br.com.eucomunico.domain.model.Category
import br.com.eucomunico.domain.model.CommunicationCard
import br.com.eucomunico.domain.model.SemanticType
import br.com.eucomunico.domain.model.SemanticType.ACTION
import br.com.eucomunico.domain.model.SemanticType.FEELING
import br.com.eucomunico.domain.model.SemanticType.LIKE
import br.com.eucomunico.domain.model.SemanticType.MOVEMENT_ACTION
import br.com.eucomunico.domain.model.SemanticType.NEED
import br.com.eucomunico.domain.model.SemanticType.NEGATION
import br.com.eucomunico.domain.model.SemanticType.PERSON
import br.com.eucomunico.domain.model.SemanticType.PLACE
import br.com.eucomunico.domain.model.SemanticType.SELF
import br.com.eucomunico.domain.model.SemanticType.SENSITIVE_ACTION
import br.com.eucomunico.domain.model.SemanticType.WANT
import br.com.eucomunico.domain.model.SemanticType.YES

/** Biblioteca inicial, incluída no próprio aplicativo. Os ids são estáveis entre versões. */
object SeedContent {

    private data class Item(
        val key: String,
        val label: String,
        val type: SemanticType,
        val picture: String = key,
    )

    private data class Group(val key: String, val name: String, val items: List<Item>)

    private val groups = listOf(
        Group(
            "pessoas", "Pessoas", listOf(
                Item("eu", "Eu", SELF),
                Item("mamae", "Mamãe", PERSON),
                Item("papai", "Papai", PERSON),
                Item("irmao", "Irmão", PERSON),
                Item("irma", "Irmã", PERSON),
                Item("avo_f", "Avó", PERSON),
                Item("avo_m", "Avô", PERSON),
                Item("professor", "Professor ou professora", PERSON),
                Item("amigo", "Amigo ou amiga", PERSON),
            ),
        ),
        Group(
            "sentimentos", "Sentimentos", listOf(
                Item("feliz", "Feliz", FEELING),
                Item("triste", "Triste", FEELING),
                Item("bravo", "Bravo", FEELING),
                Item("medo", "Com medo", FEELING),
                Item("calmo", "Calmo", FEELING),
            ),
        ),
        Group(
            "necessidades", "Necessidades", listOf(
                Item("agua", "Água", NEED),
                Item("comida", "Comida", NEED),
                Item("banheiro", "Banheiro", NEED),
                Item("sono", "Sono", NEED),
                Item("descanso", "Descanso", NEED),
                Item("dor", "Dor", NEED),
                Item("ajuda", "Ajuda", NEED),
                Item("calor", "Calor", NEED),
                Item("frio", "Frio", NEED),
            ),
        ),
        Group(
            "acoes", "Ações", listOf(
                Item("brincar", "Brincar", ACTION),
                Item("passear", "Passear", MOVEMENT_ACTION),
                Item("comer", "Comer", ACTION),
                Item("beber", "Beber", ACTION),
                Item("dormir", "Dormir", ACTION),
                Item("assistir", "Assistir", ACTION),
                Item("estudar", "Estudar", ACTION),
                // "Parar" pode ser um protesto ou um pedido urgente: não recebe sugestões.
                Item("parar", "Parar", SENSITIVE_ACTION),
            ),
        ),
        Group(
            "lugares", "Lugares", listOf(
                Item("casa", "Casa", PLACE),
                Item("escola", "Escola", PLACE),
                Item("parque", "Parque", PLACE),
                Item("clinica", "Clínica", PLACE),
            ),
        ),
        Group(
            "respostas", "Respostas", listOf(
                Item("sim", "Sim", YES),
                Item("nao", "Não", NEGATION),
                Item("quero", "Quero", WANT),
                Item("nao_quero", "Não quero", NEGATION),
                Item("gosto", "Gosto", LIKE),
                Item("nao_gosto", "Não gosto", NEGATION),
            ),
        ),
    )

    val categories: List<Category> = groups.mapIndexed { index, group ->
        Category(
            id = "category.${group.key}",
            name = group.name,
            icon = "pic:cat_${group.key}",
            displayOrder = index,
            enabled = true,
            isBuiltIn = true,
        )
    }

    val cards: List<CommunicationCard> = groups.flatMap { group ->
        group.items.mapIndexed { index, item ->
            CommunicationCard(
                id = "card.${group.key}.${item.key}",
                categoryId = "category.${group.key}",
                label = item.label,
                spokenText = item.label.lowercase(),
                imageReference = "pic:${item.picture}",
                displayOrder = index,
                enabled = true,
                isBuiltIn = true,
                semanticType = item.type,
            )
        }
    }
}
