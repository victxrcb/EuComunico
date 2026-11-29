// Regras da demonstração do site. São uma cópia, em JavaScript, das regras do aplicativo:
// PhraseComposer.kt, SentenceRuleEngine.kt, CompletionEngine.kt e Vocabulary.kt.
// Ao mudar uma regra no aplicativo, mude aqui também (confira com tools/conferir_motor.js).
(function (raiz) {
  "use strict";

  const grupos = [
    ["pessoas", "Pessoas", [
      ["eu", "Eu", "SELF"], ["mamae", "Mamãe", "PERSON"], ["papai", "Papai", "PERSON"],
      ["irmao", "Irmão", "PERSON"], ["irma", "Irmã", "PERSON"], ["avo_f", "Avó", "PERSON"],
      ["avo_m", "Avô", "PERSON"], ["professor", "Professor ou professora", "PERSON"],
      ["amigo", "Amigo ou amiga", "PERSON"],
    ]],
    ["sentimentos", "Sentimentos", [
      ["feliz", "Feliz", "FEELING"], ["triste", "Triste", "FEELING"],
      ["bravo", "Bravo", "FEELING"], ["medo", "Com medo", "FEELING"],
      ["calmo", "Calmo", "FEELING"],
    ]],
    ["necessidades", "Necessidades", [
      ["agua", "Água", "NEED"], ["comida", "Comida", "NEED"], ["banheiro", "Banheiro", "NEED"],
      ["sono", "Sono", "NEED"], ["descanso", "Descanso", "NEED"], ["dor", "Dor", "NEED"],
      ["ajuda", "Ajuda", "NEED"], ["calor", "Calor", "NEED"], ["frio", "Frio", "NEED"],
    ]],
    ["acoes", "Ações", [
      ["brincar", "Brincar", "ACTION"], ["passear", "Passear", "MOVEMENT_ACTION"],
      ["comer", "Comer", "ACTION"], ["beber", "Beber", "ACTION"], ["dormir", "Dormir", "ACTION"],
      ["assistir", "Assistir", "ACTION"], ["estudar", "Estudar", "ACTION"],
      ["parar", "Parar", "SENSITIVE_ACTION"],
    ]],
    ["lugares", "Lugares", [
      ["casa", "Casa", "PLACE"], ["escola", "Escola", "PLACE"], ["parque", "Parque", "PLACE"],
      ["clinica", "Clínica", "PLACE"],
    ]],
    ["respostas", "Respostas", [
      ["sim", "Sim", "YES"], ["nao", "Não", "NEGATION"], ["quero", "Quero", "WANT"],
      ["nao_quero", "Não quero", "NEGATION"], ["gosto", "Gosto", "LIKE"],
      ["nao_gosto", "Não gosto", "NEGATION"],
    ]],
  ];

  const categorias = grupos.map(([chave, nome]) => ({ chave, nome }));
  const cartoes = grupos.flatMap(([categoria, , itens]) =>
    itens.map(([chave, texto, tipo]) => ({
      id: `card.${categoria}.${chave}`,
      categoria,
      texto,
      fala: texto.toLocaleLowerCase("pt-BR"),
      figura: chave,
      tipo,
    })));

  // ---------- vocabulário ----------

  const ligacao = (texto, figura) => ({
    texto, fala: texto.toLocaleLowerCase("pt-BR"), figura, tipo: "CONNECTOR", cartao: null,
  });
  const P = {
    QUERO: { texto: "Quero", fala: "quero", figura: "quero", tipo: "WANT", cartao: "card.respostas.quero" },
    COM: ligacao("Com", "com"),
    PRECISO: ligacao("Preciso", "preciso"),
    PRECISO_DE: ligacao("Preciso de", "preciso"),
    ESTOU: ligacao("Estou", "estou"),
    ESTOU_COM: ligacao("Estou com", "estou"),
    VOU: ligacao("Vou", "vou"),
    GOSTO_DE: { texto: "Gosto de", fala: "gosto de", figura: "gosto", tipo: "LIKE", cartao: null },
    E: ligacao("E", "e"),
    POR_FAVOR: ligacao("Por favor", "por_favor"),
    FICAR: ligacao("Ficar", "em"),
    FICAR_COM: ligacao("Ficar com", "com"),
    IR_AO: ligacao("Ir ao", "vou"),
    QUERO_IR_AO: { texto: "Quero ir ao", fala: "quero ir ao", figura: "quero", tipo: "WANT", cartao: null },
    PRECISO_IR_AO: ligacao("Preciso ir ao", "preciso"),
  };

  const generos = {
    "card.pessoas.mamae": "f", "card.pessoas.irma": "f", "card.pessoas.avo_f": "f",
    "card.pessoas.papai": "m", "card.pessoas.irmao": "m", "card.pessoas.avo_m": "m",
    "card.lugares.escola": "f", "card.lugares.clinica": "f", "card.lugares.parque": "m",
  };
  const preposicao = (sem, masculino, feminino, figura) => (cartao) => {
    const genero = generos[cartao];
    return ligacao(genero === "m" ? masculino : genero === "f" ? feminino : sem, figura);
  };
  const em = preposicao("Em", "No", "Na", "em");
  const para = preposicao("Para", "Para o", "Para a", "para");
  const de = preposicao("De", "Do", "Da", "de");
  const pertoDe = preposicao("Perto de", "Perto do", "Perto da", "em");
  const estouEm = preposicao("Estou em", "Estou no", "Estou na", "estou");
  const vouPara = preposicao("Vou para", "Vou para o", "Vou para a", "vou");
  const irPara = preposicao("Ir para", "Ir para o", "Ir para a", "vou");

  // ---------- regras ----------

  const NEGATIVAS = new Set(["não", "nao", "nunca", "nem", "nada", "ninguém", "sem", "jamais"]);
  const pareceNegacao = (t) =>
    `${t.fala} ${t.texto}`.toLocaleLowerCase("pt-BR").split(/[^\p{L}]+/u)
      .some((palavra) => NEGATIVAS.has(palavra));
  const ehNegacao = (t) => t.tipo === "NEGATION" || pareceNegacao(t);
  const ehLigacao = (t) => t.origem === "SUGGESTION";
  const bloqueada = (frase) => frase.some((t) => !ehLigacao(t) && ehNegacao(t));

  const regrasAutomaticas = [
    { anterior: ["SELF"], atual: ["ACTION", "MOVEMENT_ACTION"], palavra: P.QUERO, exige: [] },
    { anterior: ["MOVEMENT_ACTION"], atual: ["PERSON"], palavra: P.COM, exige: ["SELF", "WANT"] },
  ];

  const proximaOrdem = (frase) => frase.reduce((maior, t) => Math.max(maior, t.ordem), 0) + 1;

  function novoToken(frase, palavra, origem, ancoras) {
    const ordem = proximaOrdem(frase);
    return {
      id: ordem, ordem, origem, ancoras: ancoras || [],
      cartao: palavra.cartao, texto: palavra.texto, fala: palavra.fala,
      figura: palavra.figura, tipo: palavra.tipo,
    };
  }

  function inserir(frase, indice, palavra, ancoras) {
    const copia = frase.slice();
    copia.splice(indice, 0, novoToken(frase, palavra, "SUGGESTION", ancoras));
    return copia;
  }

  function acrescentar(frase, token) {
    const base = ehNegacao(token) ? frase.filter((t) => !ehLigacao(t)) : frase;
    const resultado = [...base, token];
    const indice = resultado.length - 1;
    if (indice <= 0 || bloqueada(resultado)) return resultado;
    const anterior = resultado[indice - 1];
    if (ehLigacao(token) || ehLigacao(anterior)) return resultado;
    const antes = resultado.slice(0, indice).filter((t) => !ehLigacao(t));
    const regra = regrasAutomaticas.find((r) =>
      r.anterior.includes(anterior.tipo) && r.atual.includes(token.tipo) &&
      (r.exige.length === 0 || antes.some((t) => r.exige.includes(t.tipo))));
    if (!regra) return resultado;
    const exigida = antes.filter((t) => regra.exige.includes(t.tipo)).pop();
    const ancoras = [...new Set([exigida && exigida.id, anterior.id, token.id].filter(Boolean))];
    return inserir(resultado, indice, regra.palavra, ancoras);
  }

  function escolher(frase, cartao) {
    return acrescentar(frase, novoToken(frase, { ...cartao, cartao: cartao.id }, "USER"));
  }

  const mesmos = (a, b) => a.length === b.length && a.every((v, i) => v === b[i]);

  function aceitar(frase, sugestao) {
    if (sugestao.antesDe == null) {
      const ultimo = frase.length ? [frase[frase.length - 1].id] : [];
      if (!mesmos(ultimo, sugestao.ancoras)) return frase;
      return acrescentar(frase, novoToken(frase, sugestao.palavra, "PICKED"));
    }
    const indice = frase.findIndex((t) => t.id === sugestao.antesDe);
    if (indice <= 0 || bloqueada(frase) ||
        !mesmos([frase[indice - 1].id, frase[indice].id], sugestao.ancoras)) return frase;
    return inserir(frase, indice, sugestao.palavra, sugestao.ancoras);
  }

  const remover = (frase, id) =>
    frase.filter((t) => !(t.id === id || (ehLigacao(t) && t.ancoras.includes(id))));

  function apagarUltima(frase) {
    if (!frase.length) return frase;
    return remover(frase, frase.reduce((a, b) => (b.ordem > a.ordem ? b : a)).id);
  }

  const SENTIDAS = new Set(["sono", "dor", "frio", "calor"].map((c) => `card.necessidades.${c}`));
  const GOSTAVEIS = ["ACTION", "MOVEMENT_ACTION", "PERSON", "PLACE", "NEED"];
  const JUNTAVEIS = ["PERSON", "NEED", "FEELING"];

  function palavrasDeLigacao(a, b) {
    const from = a.tipo;
    const to = b.tipo;
    const fala = a.fala.trim().toLocaleLowerCase("pt-BR");
    const acao = to === "ACTION" || to === "MOVEMENT_ACTION";
    const banheiro = b.cartao === "card.necessidades.banheiro";
    if (from === "SELF" && acao) return [P.QUERO, P.VOU, P.PRECISO, P.GOSTO_DE];
    if (from === "SELF" && to === "NEED") {
      if (banheiro) return [P.QUERO_IR_AO, P.PRECISO_IR_AO];
      return SENTIDAS.has(b.cartao) ? [P.ESTOU_COM] : [P.QUERO, P.PRECISO_DE];
    }
    if (from === "SELF" && to === "FEELING") return [P.ESTOU];
    if (from === "SELF" && to === "PLACE") return [estouEm(b.cartao), vouPara(b.cartao)];
    if (from === "WANT" && to === "PLACE") return [irPara(b.cartao)];
    if (from === "WANT" && banheiro) return [P.IR_AO];
    if (from === "WANT" && to === "PERSON") return [P.FICAR_COM];
    if (from === "WANT" && to === "FEELING") return [P.FICAR];
    if (from === "MOVEMENT_ACTION" && to === "PERSON") return [P.COM, pertoDe(b.cartao)];
    if (from === "ACTION" && to === "PERSON") return [P.COM];
    if (from === "MOVEMENT_ACTION" && to === "PLACE") return [em(b.cartao), para(b.cartao)];
    if (from === "ACTION" && to === "PLACE") return [em(b.cartao)];
    if (from === "CONNECTOR" && fala === "vou" && to === "PLACE") return [para(b.cartao)];
    if (from === "CONNECTOR" && fala === "estou" && to === "PLACE") return [em(b.cartao)];
    if (from === "LIKE" && fala === "gosto" && GOSTAVEIS.includes(to)) return [de(b.cartao)];
    if (from === to && JUNTAVEIS.includes(to)) return [P.E];
    return [];
  }

  function ligacoes(frase) {
    if (bloqueada(frase)) return [];
    const indices = frase.map((_, i) => i).slice(1);
    const recente = (i) => Math.max(frase[i - 1].ordem, frase[i].ordem);
    indices.sort((a, b) => recente(b) - recente(a));
    return indices.flatMap((i) => {
      const anterior = frase[i - 1];
      const atual = frase[i];
      if (ehLigacao(anterior) || ehLigacao(atual)) return [];
      return palavrasDeLigacao(anterior, atual).map((palavra) => ({
        palavra, antesDe: atual.id, ancoras: [anterior.id, atual.id],
        anterior: anterior.texto, seguinte: atual.texto,
      }));
    });
  }

  const C = (...chaves) => chaves.map((chave) => ({ chave }));
  const L = (...palavras) => palavras.map((palavra) => ({ palavra }));
  const todos = (tipo) => [{ todos: tipo }];

  function depoisDeLigacao(fala, antes) {
    if (fala === "estou") return [...C("feliz", "triste", "bravo", "calmo", "medo"), ...L(P.COM)];
    if (fala === "estou com" || (fala === "com" && antes && antes.fala === "estou")) {
      return C("sono", "dor", "frio", "calor");
    }
    if (fala.endsWith("com")) return todos("PERSON");
    if (fala === "vou") return C("passear", "brincar", "parque", "escola", "casa", "dormir");
    if (fala === "preciso") return C("ajuda", "agua", "descanso", "dormir");
    if (fala === "preciso de") return C("ajuda", "agua", "comida", "descanso");
    if (fala.endsWith(" ao")) return C("banheiro");
    if (fala === "ficar") return C("calmo", "feliz");
    if (fala === "e") return antes ? todos(antes.tipo) : [];
    if (fala.startsWith("para") || fala.startsWith("vou para") || fala.startsWith("ir para") ||
        ["em", "no", "na"].includes(fala) || fala.startsWith("estou ")) return todos("PLACE");
    if (["de", "do", "da"].includes(fala)) {
      return C("brincar", "passear", "comer", "assistir", "agua");
    }
    return [];
  }

  function candidatas(frase) {
    const ultima = frase[frase.length - 1];
    if (!ultima) return C("eu", "quero", "sim", "nao");
    const fala = ultima.fala.trim().toLocaleLowerCase("pt-BR");
    switch (ultima.tipo) {
      case "SELF": return [...C("quero", "nao_quero"), ...L(P.ESTOU, P.VOU), ...C("gosto")];
      case "WANT":
        if (fala.endsWith(" ao")) return C("banheiro");
        if (fala.startsWith("preciso")) return C("agua", "comida", "ajuda", "descanso");
        return C("brincar", "agua", "comer", "passear", "comida", "ajuda");
      case "NEGATION":
        if (fala === "não") return C("quero", "gosto");
        if (fala === "não quero") {
          return C("brincar", "comer", "beber", "dormir", "estudar", "passear");
        }
        return fala === "não gosto" ? L(de(null)) : [];
      case "LIKE": {
        const atividades = C("brincar", "passear", "comer", "assistir");
        return fala.endsWith(" de") ? atividades : [...L(de(null)), ...atividades];
      }
      case "FEELING": return L(P.E);
      case "NEED": return L(P.POR_FAVOR, P.E);
      case "PERSON": return L(P.E, P.POR_FAVOR);
      case "PLACE": return L(P.COM, P.E, P.POR_FAVOR);
      case "YES": return [...C("quero"), ...L(P.POR_FAVOR)];
      case "MOVEMENT_ACTION":
        return [...L(P.COM), ...C("parque", "escola", "casa", "clinica")];
      case "ACTION":
        if (ultima.cartao === "card.acoes.beber") return [...C("agua"), ...L(P.COM)];
        if (ultima.cartao === "card.acoes.comer") return [...C("comida"), ...L(P.COM)];
        return [...L(P.COM), ...C("casa", "escola", "parque")];
      case "CONNECTOR": return depoisDeLigacao(fala, frase[frase.length - 2]);
      default: return [];
    }
  }

  function proximas(frase) {
    const ultima = frase[frase.length - 1];
    const presentes = new Set(frase.map((t) => t.cartao).filter(Boolean));
    const doCartao = (c) => ({ ...c, cartao: c.id });
    const vistas = new Set();
    return candidatas(frase)
      .flatMap((c) => {
        if (c.palavra) return [c.palavra];
        if (c.chave) return cartoes.filter((k) => k.figura === c.chave).map(doCartao);
        return cartoes.filter((k) => k.tipo === c.todos && !presentes.has(k.id)).map(doCartao);
      })
      .filter((p) => !vistas.has(p.texto) && vistas.add(p.texto))
      .filter((p) => !ultima || p.fala.toLowerCase() !== ultima.fala.toLowerCase())
      .map((palavra) => ({
        palavra, antesDe: null, ancoras: ultima ? [ultima.id] : [],
        anterior: ultima ? ultima.texto : null, seguinte: null,
      }));
  }

  const sugestoes = (frase, limite = 6) =>
    [...ligacoes(frase).slice(0, 2), ...proximas(frase)].slice(0, limite);

  const textoFalado = (frase) =>
    frase.map((t) => t.fala.trim()).filter(Boolean).join(" ");

  // Tudo o que a demonstração pode falar: usado para gerar os áudios (tools/gerar_voz.py).
  const concordancias = [em, para, de, pertoDe, estouEm, vouPara, irPara].flatMap((fazer) =>
    ["card.lugares.casa", "card.lugares.parque", "card.lugares.escola"].map(fazer));
  const falas = [...new Set(
    [...cartoes, ...Object.values(P), ...concordancias].map((palavra) => palavra.fala),
  )];

  const motor = {
    categorias, cartoes, falas, escolher, aceitar, remover, apagarUltima, sugestoes,
    textoFalado,
  };
  raiz.Motor = motor;
  if (typeof module !== "undefined") module.exports = motor;
})(typeof window !== "undefined" ? window : globalThis);
