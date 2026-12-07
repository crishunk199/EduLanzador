// Funciones compartidas por los juegos
const $ = (s, r = document) => r.querySelector(s);

function mezclar(arr) {
  const a = arr.slice();
  for (let i = a.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [a[i], a[j]] = [a[j], a[i]];
  }
  return a;
}

function renglones(texto) {
  return (texto || "").split("\n").map(s => s.trim()).filter(Boolean);
}

// h("div", {class: "x", onclick: fn}, "texto", otroNodo)
function h(tag, attrs = {}, ...hijos) {
  const e = document.createElement(tag);
  for (const [k, v] of Object.entries(attrs)) {
    if (k.startsWith("on")) e.addEventListener(k.slice(2), v);
    else if (k === "class") e.className = v;
    else e.setAttribute(k, v);
  }
  for (const c of hijos.flat()) e.append(c instanceof Node ? c : document.createTextNode(c));
  return e;
}

function festejo(mensaje, emoji = "🎉") {
  const capa = h("div", { class: "festejo", onclick: () => capa.remove() },
    h("div", { class: "festejo-caja" },
      h("div", { class: "festejo-emoji" }, emoji),
      h("div", {}, mensaje),
      h("div", { class: "ayuda", style: "margin-top:12px" }, "Toca para cerrar")));
  document.body.append(capa);
}

function aviso(contenedor, texto) {
  contenedor.append(h("div", { class: "vacio" }, texto));
}

document.addEventListener("DOMContentLoaded", () => {
  const sel = $("#conjunto");
  const zona = $("#juego");
  if (!sel || !zona || typeof iniciar !== "function") return;
  const cargar = () => {
    zona.innerHTML = "";
    const conjunto = window.SETS[+sel.value];
    iniciar(conjunto.texto, zona);
    history.replaceState(null, "", "?set=" + sel.value);
  };
  sel.addEventListener("change", cargar);
  cargar();
});
