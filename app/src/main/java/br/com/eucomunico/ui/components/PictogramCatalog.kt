// Gerado por tools/gerar_recursos.py. Não edite manualmente.
package br.com.eucomunico.ui.components

import br.com.eucomunico.R

data class Pictogram(val key: String, val description: String, val resId: Int)

/** Pictogramas próprios incluídos no aplicativo (disponíveis offline). */
object PictogramCatalog {
    val all: List<Pictogram> = listOf(
        Pictogram("eu", "Eu", R.drawable.pic_eu),
        Pictogram("mamae", "Mamãe", R.drawable.pic_mamae),
        Pictogram("papai", "Papai", R.drawable.pic_papai),
        Pictogram("irmao", "Irmão", R.drawable.pic_irmao),
        Pictogram("irma", "Irmã", R.drawable.pic_irma),
        Pictogram("avo_f", "Avó", R.drawable.pic_avo_f),
        Pictogram("avo_m", "Avô", R.drawable.pic_avo_m),
        Pictogram("professor", "Professor ou professora", R.drawable.pic_professor),
        Pictogram("amigo", "Amigo ou amiga", R.drawable.pic_amigo),
        Pictogram("feliz", "Feliz", R.drawable.pic_feliz),
        Pictogram("triste", "Triste", R.drawable.pic_triste),
        Pictogram("bravo", "Bravo", R.drawable.pic_bravo),
        Pictogram("medo", "Com medo", R.drawable.pic_medo),
        Pictogram("calmo", "Calmo", R.drawable.pic_calmo),
        Pictogram("agua", "Água", R.drawable.pic_agua),
        Pictogram("comida", "Comida", R.drawable.pic_comida),
        Pictogram("banheiro", "Banheiro", R.drawable.pic_banheiro),
        Pictogram("sono", "Sono", R.drawable.pic_sono),
        Pictogram("descanso", "Descanso", R.drawable.pic_descanso),
        Pictogram("dor", "Dor", R.drawable.pic_dor),
        Pictogram("ajuda", "Ajuda", R.drawable.pic_ajuda),
        Pictogram("calor", "Calor", R.drawable.pic_calor),
        Pictogram("frio", "Frio", R.drawable.pic_frio),
        Pictogram("brincar", "Brincar", R.drawable.pic_brincar),
        Pictogram("passear", "Passear", R.drawable.pic_passear),
        Pictogram("comer", "Comer", R.drawable.pic_comer),
        Pictogram("beber", "Beber", R.drawable.pic_beber),
        Pictogram("dormir", "Dormir", R.drawable.pic_dormir),
        Pictogram("assistir", "Assistir", R.drawable.pic_assistir),
        Pictogram("estudar", "Estudar", R.drawable.pic_estudar),
        Pictogram("parar", "Parar", R.drawable.pic_parar),
        Pictogram("casa", "Casa", R.drawable.pic_casa),
        Pictogram("escola", "Escola", R.drawable.pic_escola),
        Pictogram("parque", "Parque", R.drawable.pic_parque),
        Pictogram("clinica", "Clínica", R.drawable.pic_clinica),
        Pictogram("sim", "Sim", R.drawable.pic_sim),
        Pictogram("nao", "Não", R.drawable.pic_nao),
        Pictogram("quero", "Quero", R.drawable.pic_quero),
        Pictogram("nao_quero", "Não quero", R.drawable.pic_nao_quero),
        Pictogram("gosto", "Gosto", R.drawable.pic_gosto),
        Pictogram("nao_gosto", "Não gosto", R.drawable.pic_nao_gosto),
        Pictogram("com", "Com", R.drawable.pic_com),
        Pictogram("e", "E (juntar)", R.drawable.pic_e),
        Pictogram("para", "Para", R.drawable.pic_para),
        Pictogram("em", "Em (dentro)", R.drawable.pic_em),
        Pictogram("de", "De", R.drawable.pic_de),
        Pictogram("estou", "Estou", R.drawable.pic_estou),
        Pictogram("preciso", "Preciso", R.drawable.pic_preciso),
        Pictogram("vou", "Vou", R.drawable.pic_vou),
        Pictogram("por_favor", "Por favor", R.drawable.pic_por_favor),
        Pictogram("estrela", "Estrela", R.drawable.pic_estrela),
        Pictogram("coracao", "Coração", R.drawable.pic_coracao),
        Pictogram("bola", "Bola", R.drawable.pic_bola),
        Pictogram("musica", "Música", R.drawable.pic_musica),
        Pictogram("livro", "Livro", R.drawable.pic_livro),
        Pictogram("animal", "Animal de estimação", R.drawable.pic_animal),
        Pictogram("roupa", "Roupa", R.drawable.pic_roupa),
        Pictogram("banho", "Banho", R.drawable.pic_banho),
        Pictogram("carro", "Carro", R.drawable.pic_carro),
        Pictogram("pergunta", "Pergunta", R.drawable.pic_pergunta),
        Pictogram("cat_pessoas", "Pessoas", R.drawable.pic_cat_pessoas),
        Pictogram("cat_sentimentos", "Sentimentos", R.drawable.pic_cat_sentimentos),
        Pictogram("cat_necessidades", "Necessidades", R.drawable.pic_cat_necessidades),
        Pictogram("cat_acoes", "Ações", R.drawable.pic_cat_acoes),
        Pictogram("cat_lugares", "Lugares", R.drawable.pic_cat_lugares),
        Pictogram("cat_respostas", "Respostas", R.drawable.pic_cat_respostas),
    )

    private val byKey = all.associateBy { it.key }

    fun find(key: String): Pictogram? = byKey[key]
}
