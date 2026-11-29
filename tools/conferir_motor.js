// Compara as regras da demonstração do site com as do aplicativo.
//
//   1) Grave o comportamento do aplicativo (PowerShell):
//      $env:CONFERIR_SITE = "1"
//      .\gradlew.bat :app:testDebugUnitTest --tests "*ParidadeDoSiteTest" --rerun
//   2) node tools/conferir_motor.js
"use strict";

const fs = require("fs");
const path = require("path");
const M = require("../site/motor.js");

const arquivo = path.join(__dirname, "../app/build/paridade-site.txt");
const linhas = fs.readFileSync(arquivo, "utf8").split("\n").filter(Boolean);

const descrever = (frase) =>
  frase.map((t) => `${t.texto}/${t.fala}/${t.origem}`).join(";") +
  " => " +
  M.sugestoes(frase)
    .map((s) => `${s.palavra.texto}/${s.palavra.fala}/${s.antesDe ?? "fim"}`)
    .join(";");

function montar(caminho) {
  return caminho.split(",").filter(Boolean).reduce((frase, passo) => {
    if (passo.startsWith("card.")) {
      return M.escolher(frase, M.cartoes.find((c) => c.id === passo));
    }
    if (passo === "a") return M.apagarUltima(frase);
    const indice = Number(passo.slice(1));
    if (passo[0] === "s") return M.aceitar(frase, M.sugestoes(frase)[indice]);
    return M.remover(frase, frase[indice].id);
  }, []);
}

const diferencas = [];
for (const linha of linhas) {
  const corte = linha.indexOf(" :: ");
  const caminho = linha.slice(0, corte);
  const esperado = linha.slice(corte + 4);
  const obtido = descrever(montar(caminho));
  if (obtido !== esperado) diferencas.push({ caminho, esperado, obtido });
}

console.log(`${linhas.length} situações conferidas, ${diferencas.length} diferentes.`);
for (const d of diferencas.slice(0, 15)) console.log(d);
process.exit(diferencas.length ? 1 : 0);
