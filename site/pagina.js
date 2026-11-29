(function () {
  "use strict";

  const $ = (id) => document.getElementById(id);
  const el = (tag, classe, texto) => {
    const no = document.createElement(tag);
    if (classe) no.className = classe;
    if (texto != null) no.textContent = texto;
    return no;
  };
  const figura = (chave) => {
    const img = el("img");
    img.src = `assets/pic/${chave}.svg`;
    img.alt = "";
    img.width = 96;
    img.height = 96;
    return img;
  };
  const botao = (classe, rotulo, aoTocar) => {
    const b = el("button", classe);
    b.type = "button";
    if (rotulo != null) b.textContent = rotulo;
    b.addEventListener("click", aoTocar);
    return b;
  };

  // ---------- demonstração ----------

  function demonstracao() {
    const M = window.Motor;
    let frase = [];
    let categoria = null;
    let confirmando = false;
    let falando = false;

    const voz = window.speechSynthesis;
    // Só vozes do próprio aparelho: vozes de rede enviariam a frase a um servidor.
    const vozLocal = () => {
      if (!voz) return null;
      const locais = voz.getVoices().filter((v) => v.localService && /^pt([-_]|$)/i.test(v.lang));
      return locais.find((v) => /br/i.test(v.lang)) || locais[0] || null;
    };
    if (voz) voz.getVoices();

    function avisar(texto) {
      $("aviso-voz").textContent = texto;
      $("aviso-voz").hidden = !texto;
    }

    function parar() {
      if (voz) voz.cancel();
      falando = false;
      $("falar").textContent = "Falar";
    }

    function falar(texto) {
      parar();
      avisar("");
      const escolhida = vozLocal();
      if (!escolhida) {
        avisar("Este navegador não tem uma voz em português instalada no aparelho. No aplicativo, a voz é a do aparelho.");
        return;
      }
      const fala = new SpeechSynthesisUtterance(texto);
      fala.voice = escolhida;
      fala.lang = escolhida.lang;
      fala.rate = 0.95;
      const terminou = () => {
        falando = false;
        $("falar").textContent = "Falar";
      };
      fala.onend = terminou;
      fala.onerror = (evento) => {
        terminou();
        // Parar de propósito também chega aqui; só as falhas de verdade são avisadas.
        if (!["canceled", "interrupted"].includes(evento.error)) {
          avisar("O navegador não conseguiu falar a frase. No aplicativo, a voz é a do aparelho.");
        }
      };
      falando = true;
      $("falar").textContent = "Parar";
      voz.speak(fala);
    }

    function mudar(nova) {
      if (nova === frase) return;
      parar();
      avisar("");
      confirmando = false;
      frase = nova;
      desenharFrase();
      desenharSugestoes();
    }

    function desenharFrase() {
      const lista = $("palavras");
      lista.replaceChildren(...frase.map((token) => {
        const sugerida = token.origem !== "USER";
        const item = el("li", sugerida ? "palavra sugerida" : "palavra");
        if (sugerida) item.append(el("span", "selo", "Sugestão"));
        item.append(figura(token.figura), el("span", "texto", token.texto));
        const remover = botao("remover", "Remover", () => {
          mudar(M.remover(frase, token.id));
          $("quadro-titulo").focus({ preventScroll: true });
        });
        remover.setAttribute("aria-label", `Remover ${token.texto}`);
        item.append(remover);
        return item;
      }));
      const vazia = frase.length === 0;
      $("vazio").hidden = !vazia;
      $("leitura").textContent = vazia ? "" : `Frase: ${M.textoFalado(frase)}`;
      $("falar").disabled = vazia;
      $("apagar").disabled = vazia;
      $("limpar").disabled = vazia;
      $("limpar").textContent = confirmando ? "Confirmar limpeza" : "Limpar tudo";
      lista.scrollTop = lista.scrollHeight;
    }

    function desenharSugestoes() {
      const lista = M.sugestoes(frase);
      const itens = lista.map((sugestao, posicao) => {
        const b = botao("sugestao", null, () => {
          mudar(M.aceitar(frase, sugestao));
          const mesma = $("sugestoes").children[posicao] || $("sugestoes").lastElementChild;
          if (mesma && mesma.focus) mesma.focus({ preventScroll: true });
        });
        b.append(figura(sugestao.palavra.figura), el("span", "texto", sugestao.palavra.texto));
        if (sugestao.antesDe != null) {
          b.append(el("span", "onde", `antes de ${sugestao.seguinte}`));
        }
        return b;
      });
      $("sugestoes").replaceChildren(
        ...(itens.length ? itens : [el("p", "sem", "Nenhuma sugestão agora.")]),
      );
    }

    function desenharQuadro() {
      const naCategoria = categoria != null;
      $("voltar").hidden = !naCategoria;
      $("quadro-titulo").textContent = naCategoria ? categoria.nome : "Categorias";
      const quadro = $("cartoes");
      quadro.classList.toggle("categorias", !naCategoria);
      if (!naCategoria) {
        quadro.replaceChildren(...M.categorias.map((c) => {
          const b = botao(`cartao cat-${c.chave}`, null, () => abrir(c));
          b.append(figura(`cat_${c.chave}`), el("span", "texto", c.nome));
          return b;
        }));
        return;
      }
      quadro.replaceChildren(...M.cartoes
        .filter((c) => c.categoria === categoria.chave)
        .map((c) => {
          const b = botao(`cartao cat-${c.categoria}`, null, () => mudar(M.escolher(frase, c)));
          b.append(figura(c.figura), el("span", "texto", c.texto));
          return b;
        }));
    }

    function abrir(nova) {
      categoria = nova;
      desenharQuadro();
      $("quadro-titulo").focus({ preventScroll: true });
    }

    $("voltar").addEventListener("click", () => abrir(null));
    $("falar").addEventListener("click", () => {
      if (falando) parar();
      else falar(M.textoFalado(frase));
    });
    $("apagar").addEventListener("click", () => mudar(M.apagarUltima(frase)));
    $("limpar").addEventListener("click", () => {
      if (confirmando) {
        mudar([]);
        return;
      }
      confirmando = true;
      desenharFrase();
    });
    $("limpar").addEventListener("blur", () => {
      if (!confirmando) return;
      confirmando = false;
      desenharFrase();
    });
    window.addEventListener("pagehide", parar);

    $("aparelho").hidden = false;
    desenharQuadro();
    desenharFrase();
    desenharSugestoes();
  }

  // ---------- abas ----------

  function abas() {
    document.querySelectorAll("[data-abas]").forEach((grupo) => {
      const botoes = [...grupo.querySelectorAll('[role="tab"]')];
      const ativar = (escolhido) => {
        botoes.forEach((b) => {
          const ativo = b === escolhido;
          b.setAttribute("aria-selected", String(ativo));
          b.tabIndex = ativo ? 0 : -1;
          $(b.getAttribute("aria-controls")).hidden = !ativo;
        });
      };
      botoes.forEach((b, i) => {
        b.addEventListener("click", () => ativar(b));
        b.addEventListener("keydown", (evento) => {
          const passo = { ArrowRight: 1, ArrowLeft: -1 }[evento.key];
          if (!passo) return;
          evento.preventDefault();
          const outro = botoes[(i + passo + botoes.length) % botoes.length];
          ativar(outro);
          outro.focus();
        });
      });
    });
  }

  // ---------- passos de instalação ----------

  function passos() {
    // O progresso fica só neste navegador; se o armazenamento falhar, a página segue normal.
    const ler = (chave) => {
      try {
        const valor = JSON.parse(localStorage.getItem(chave));
        return Array.isArray(valor) ? valor : [];
      } catch {
        return [];
      }
    };
    const gravar = (chave, valor) => {
      try {
        localStorage.setItem(chave, JSON.stringify(valor));
      } catch { /* modo privado ou armazenamento bloqueado */ }
    };
    document.querySelectorAll("[data-passos]").forEach((lista) => {
      const nome = lista.dataset.passos;
      const chave = `eucomunico-passos-${nome}`;
      const caixas = [...lista.querySelectorAll("input")];
      const aviso = document.querySelector(`[data-progresso="${nome}"]`);
      const salvos = ler(chave);
      const atualizar = () => {
        const feitos = caixas.filter((c) => c.checked).length;
        aviso.textContent = feitos === caixas.length
          ? "Tudo pronto. Abra o Eu Comunico e toque em Começar."
          : `${feitos} de ${caixas.length} passos concluídos.`;
      };
      caixas.forEach((caixa, i) => {
        caixa.checked = salvos[i] === true;
        caixa.addEventListener("change", () => {
          gravar(chave, caixas.map((c) => c.checked));
          atualizar();
        });
      });
      atualizar();
    });
  }

  // ---------- copiar códigos ----------

  function copiar() {
    if (!navigator.clipboard) return;
    document.querySelectorAll("[data-copiar]").forEach((b) => {
      b.hidden = false;
      b.addEventListener("click", async () => {
        try {
          await navigator.clipboard.writeText($(b.dataset.copiar).textContent);
          b.textContent = "Copiado";
        } catch {
          b.textContent = "Não foi possível copiar";
        }
        setTimeout(() => { b.textContent = "Copiar"; }, 2500);
      });
    });
  }

  demonstracao();
  abas();
  passos();
  copiar();
})();
