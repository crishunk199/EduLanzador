// Ruleta: elige un elemento al azar
const COLORES = ["#1f6f5c", "#e8a33d", "#2d5a8a", "#c4554d", "#7a4e2d", "#6b4c9a", "#3d8a6b", "#b5773a"];

function iniciar(texto, zona) {
  let items = renglones(texto);
  let rot = 0, girando = false;
  const tam = Math.max(260, Math.min(window.innerWidth - 40, window.innerHeight - 260, 560));
  const lienzo = h("canvas", { width: tam, height: tam });
  const ctx = lienzo.getContext("2d");
  const resultado = h("div", { class: "ruleta-resultado" }, "");
  const quitar = h("input", { type: "checkbox", id: "quitar" });
  const boton = h("button", { class: "ambar", style: "font-size:1.4rem;padding:16px 40px", onclick: girar }, "🎡 ¡Girar!");
  const reiniciar = h("button", { class: "gris", onclick: () => { items = renglones(texto); dibujar(); resultado.textContent = ""; } }, "↺ Reiniciar lista");

  zona.append(
    h("div", { class: "ruleta-zona" }, h("div", { class: "ruleta-flecha" }, "🔻"), lienzo),
    resultado,
    h("div", { class: "fila" }, boton, reiniciar,
      h("label", { class: "fila", style: "gap:6px" }, quitar, "Quitar al que salga")));

  function dibujar() {
    const r = tam / 2, n = items.length;
    ctx.clearRect(0, 0, tam, tam);
    if (!n) {
      ctx.fillStyle = "#9fc5b8"; ctx.font = "20px sans-serif"; ctx.textAlign = "center";
      ctx.fillText("Lista vacía — reinicia", r, r); return;
    }
    const seg = 2 * Math.PI / n;
    for (let i = 0; i < n; i++) {
      const a0 = rot + i * seg;
      ctx.beginPath(); ctx.moveTo(r, r); ctx.arc(r, r, r - 4, a0, a0 + seg); ctx.closePath();
      ctx.fillStyle = COLORES[i % COLORES.length]; ctx.fill();
      ctx.strokeStyle = "#10201c"; ctx.lineWidth = 3; ctx.stroke();
      const medio = a0 + seg / 2;
      const izquierda = Math.cos(medio) < 0; // en la mitad izquierda se voltea para que no quede de cabeza
      ctx.save(); ctx.translate(r, r); ctx.rotate(izquierda ? medio + Math.PI : medio);
      ctx.fillStyle = "#fff"; ctx.textAlign = izquierda ? "left" : "right"; ctx.textBaseline = "middle";
      const fuente = Math.max(12, Math.min(26, 300 / n + 8));
      ctx.font = `bold ${fuente}px sans-serif`;
      let t = items[i]; if (t.length > 22) t = t.slice(0, 21) + "…";
      ctx.fillText(t, izquierda ? -(r - 18) : r - 18, 0); ctx.restore();
    }
    ctx.beginPath(); ctx.arc(r, r, 26, 0, 2 * Math.PI); ctx.fillStyle = "#10201c"; ctx.fill();
  }

  function ganador() {
    const seg = 2 * Math.PI / items.length;
    let th = (-Math.PI / 2 - rot) % (2 * Math.PI);
    if (th < 0) th += 2 * Math.PI;
    return Math.floor(th / seg) % items.length;
  }

  function girar() {
    if (girando || items.length === 0) return;
    girando = true; resultado.textContent = "…";
    const inicio = rot, extra = (5 + Math.random() * 4) * 2 * Math.PI + Math.random() * 2 * Math.PI;
    const dur = 4200, t0 = performance.now();
    function paso(t) {
      const p = Math.min(1, (t - t0) / dur);
      rot = inicio + extra * (1 - Math.pow(1 - p, 3));
      dibujar();
      if (p < 1) return requestAnimationFrame(paso);
      girando = false;
      const i = ganador(), elegido = items[i];
      resultado.textContent = "⭐ " + elegido;
      if (quitar.checked) setTimeout(() => { items.splice(i, 1); dibujar(); }, 1500);
    }
    requestAnimationFrame(paso);
  }

  dibujar();
}
