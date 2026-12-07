// Preguntas de opción múltiple. Formato: pregunta, opciones (*correcta), renglón en blanco.
function leerPreguntas(texto) {
  return (texto || "").split(/\n\s*\n/).map(b => renglones(b)).filter(b => b.length >= 3).map(b => ({
    pregunta: b[0],
    opciones: b.slice(1).map(o => ({ txt: o.replace(/^\*\s*/, ""), ok: o.startsWith("*") })),
  })).filter(p => p.opciones.some(o => o.ok));
}

function iniciar(texto, zona) {
  const preguntas = mezclar(leerPreguntas(texto));
  if (!preguntas.length) return aviso(zona, "No hay preguntas válidas. Marca la respuesta correcta con * al inicio.");
  let i = 0, puntos = 0;
  const caja = h("div", { class: "quiz" });
  zona.append(caja);

  function mostrar() {
    caja.innerHTML = "";
    if (i >= preguntas.length) {
      const pct = Math.round(100 * puntos / preguntas.length);
      const emoji = pct === 100 ? "🏆" : pct >= 70 ? "🌟" : pct >= 40 ? "👍" : "💪";
      festejo(`${puntos} de ${preguntas.length} correctas`, emoji);
      caja.append(h("div", { class: "vacio" }, `Resultado: ${puntos} / ${preguntas.length}`),
        h("div", { style: "text-align:center" },
          h("button", { class: "ambar", onclick: () => { zona.innerHTML = ""; iniciar(texto, zona); } }, "↺ Jugar otra vez")));
      return;
    }
    const p = preguntas[i];
    caja.append(
      h("div", { class: "progreso" }, h("span", {}, `Pregunta ${i + 1} de ${preguntas.length}`), h("span", {}, `⭐ ${puntos}`)),
      h("div", { class: "quiz-pregunta" }, p.pregunta));
    const botones = mezclar(p.opciones).map(o => {
      const b = h("button", { class: "quiz-opcion", onclick: () => responder(o, b) }, o.txt);
      b.dato = o;
      return b;
    });
    caja.append(...botones);

    function responder(o, b) {
      if (caja.dataset.respondida === "1") return;
      caja.dataset.respondida = "1";
      if (o.ok) puntos++; else b.classList.add("mal");
      botones.forEach(x => { if (x.dato.ok) x.classList.add("bien"); });
      caja.append(h("div", { style: "text-align:center;margin-top:10px" },
        h("div", { style: "font-size:1.5rem;margin-bottom:12px" }, o.ok ? "✅ ¡Correcto!" : "❌ Casi…"),
        h("button", { class: "ambar", onclick: () => { i++; delete caja.dataset.respondida; mostrar(); } },
          i + 1 < preguntas.length ? "Siguiente →" : "Ver resultado")));
    }
  }
  mostrar();
}
