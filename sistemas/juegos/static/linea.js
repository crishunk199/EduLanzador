// Línea del tiempo: tocar los sucesos en el orden correcto. Formato: clave | suceso
function iniciar(texto, zona) {
  const sucesos = renglones(texto).map((l, idx) => {
    const [clave, ...resto] = l.split("|");
    const num = parseFloat(String(clave).replace(/[^\d.-]/g, ""));
    return { clave: clave.trim(), txt: resto.join("|").trim() || clave.trim(), orden: isNaN(num) ? idx : num, idx };
  });
  if (sucesos.length < 2) return aviso(zona, "Se necesitan al menos 2 sucesos con el formato  fecha | suceso");
  const correcto = sucesos.slice().sort((a, b) => a.orden - b.orden || a.idx - b.idx);

  let monton = mezclar(sucesos), linea = [], revisado = false;
  const caja = h("div", { class: "linea" });
  zona.append(caja);

  function pintar() {
    caja.innerHTML = "";
    caja.append(h("p", { class: "ayuda" }, "Toca los sucesos del PRIMERO al ÚLTIMO. Toca uno de la línea para regresarlo."));
    const lista = h("div", { class: "linea-lista" });
    if (!linea.length) lista.append(h("div", { class: "ayuda" }, "Aquí se va armando tu línea del tiempo…"));
    linea.forEach((s, pos) => {
      let clase = "suceso";
      if (revisado) clase += correcto[pos] === s ? " bien" : " mal";
      lista.append(h("div", { class: clase, onclick: () => { if (revisado) return; linea.splice(pos, 1); monton.push(s); pintar(); } },
        revisado ? h("span", { class: "clave" }, s.clave) : "", `${pos + 1}. ${s.txt}`));
    });
    caja.append(h("h3", {}, "🕰️ Mi línea del tiempo"), lista);

    if (monton.length) {
      const m = h("div", { class: "monton" });
      monton.forEach(s => m.append(h("div", { class: "suceso", onclick: () => { linea.push(s); monton = monton.filter(x => x !== s); pintar(); } }, s.txt)));
      caja.append(h("h3", {}, "Sucesos por acomodar"), m);
    } else if (!revisado) {
      caja.append(h("div", { style: "text-align:center" }, h("button", { class: "ambar", onclick: revisar }, "✔ Revisar")));
    } else {
      caja.append(h("div", { style: "text-align:center" },
        h("button", { class: "gris", onclick: () => { zona.innerHTML = ""; iniciar(texto, zona); } }, "↺ Intentar de nuevo")));
    }
  }

  function revisar() {
    revisado = true;
    const bien = linea.filter((s, pos) => correcto[pos] === s).length;
    pintar();
    festejo(bien === linea.length ? "¡Todo en orden!" : `${bien} de ${linea.length} en su lugar`, bien === linea.length ? "🏆" : "🧐");
  }
  pintar();
}
