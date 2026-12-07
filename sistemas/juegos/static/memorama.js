// Memorama: encontrar parejas "a = b"
function iniciar(texto, zona) {
  const parejas = renglones(texto)
    .map(l => l.split("=").map(s => s.trim()))
    .filter(p => p.length >= 2 && p[0] && p[1]);
  if (parejas.length < 2) return aviso(zona, "Se necesitan al menos 2 parejas con el formato  a = b");

  const cartas = mezclar(parejas.flatMap((p, i) => [{ id: i, txt: p[0] }, { id: i, txt: p[1] }]));
  const cols = cartas.length <= 8 ? 4 : cartas.length <= 12 ? 4 : cartas.length <= 20 ? 5 : 6;
  const tablero = h("div", { class: "memo", style: `grid-template-columns:repeat(${cols},1fr)` });
  const marcador = h("div", { class: "progreso", style: "width:100%;max-width:900px" });
  let abiertas = [], intentos = 0, encontradas = 0, bloqueado = false;

  function actualizar() {
    marcador.innerHTML = "";
    marcador.append(h("span", {}, `Intentos: ${intentos}`), h("span", {}, `Parejas: ${encontradas} / ${parejas.length}`));
  }

  cartas.forEach(c => {
    const el = h("div", { class: "carta oculta", onclick: () => voltear(c, el) }, "❓");
    c.el = el;
    tablero.append(el);
  });

  function voltear(c, el) {
    if (bloqueado || c.lista || abiertas.includes(c)) return;
    el.className = "carta visible"; el.textContent = c.txt;
    abiertas.push(c);
    if (abiertas.length < 2) return;
    intentos++;
    const [a, b] = abiertas;
    if (a.id === b.id) {
      a.lista = b.lista = true;
      a.el.className = b.el.className = "carta lista";
      abiertas = []; encontradas++;
      actualizar();
      if (encontradas === parejas.length) setTimeout(() => festejo(`¡Lo lograste en ${intentos} intentos!`), 400);
    } else {
      bloqueado = true; actualizar();
      setTimeout(() => {
        [a, b].forEach(x => { x.el.className = "carta oculta"; x.el.textContent = "❓"; });
        abiertas = []; bloqueado = false;
      }, 1100);
    }
  }

  zona.append(marcador, tablero,
    h("button", { class: "gris", onclick: () => { zona.innerHTML = ""; iniciar(texto, zona); } }, "↺ Revolver otra vez"));
  actualizar();
}
