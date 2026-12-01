// Slot cycling and tooltips, picture zoom, sortable tables. Everything listens on the document, so it keeps working
// when the theme swaps page content without a reload.
(() => {
  const tip = document.createElement("div");
  tip.id = "mcr-tip";
  let step = 0;
  let held = null; // the panel under the pointer stands still, as in JEI

  const alternatives = slot => slot.mcr || (slot.mcr = JSON.parse(slot.dataset.alts));
  const current = slot => alternatives(slot)[(slot.mcrAt || 0) % alternatives(slot).length];

  setInterval(() => {
    step++;
    for (const slot of document.querySelectorAll(".mcr-slot")) {
      const all = alternatives(slot);
      if (all.length < 2 || slot.closest(".mcr-panel") === held) continue;
      // One shared step, so slots that go together (a part and what it makes) stay matched.
      slot.mcrAt = step;
      const [name, source, link, amount] = current(slot);
      const image = slot.firstElementChild;
      image.src = source;
      image.alt = name;
      slot.lastElementChild.textContent = amount > 1 ? amount : "";
      if (link) slot.setAttribute("href", link);
      else slot.removeAttribute("href");
    }
  }, 1000);

  const show = event => {
    const slot = event.target.closest?.(".mcr-slot");
    held = event.target.closest?.(".mcr-panel") || null;
    if (!slot) {
      tip.style.display = "none";
      return;
    }
    if (!tip.isConnected) document.body.appendChild(tip);
    const [name, , , amount] = current(slot);
    tip.textContent = amount > 1 ? `${name} × ${amount}` : name;
    tip.style.display = "block";
    const left = Math.min(event.clientX + 14, window.innerWidth - tip.offsetWidth - 6);
    tip.style.left = `${Math.max(6, left)}px`;
    tip.style.top = `${Math.max(6, event.clientY - 34)}px`;
  };
  document.addEventListener("mousemove", show);
  document.addEventListener("scroll", () => { tip.style.display = "none"; held = null; }, true);

  document.addEventListener("click", event => {
    const zoom = event.target.closest?.("#mcr-zoom");
    if (zoom) { zoom.remove(); return; }
    const picture = event.target.closest?.(".md-typeset figure:not(.mcr) img");
    if (picture && !picture.closest("a")) {
      const over = document.createElement("div");
      over.id = "mcr-zoom";
      over.appendChild(picture.cloneNode());
      document.body.appendChild(over);
      return;
    }
    const head = event.target.closest?.(".md-typeset table:not([class]) thead th");
    if (!head) return;
    const body = head.closest("table").tBodies[0];
    const column = head.cellIndex;
    const up = head.getAttribute("aria-sort") !== "ascending";
    for (const other of head.parentElement.cells) other.removeAttribute("aria-sort");
    head.setAttribute("aria-sort", up ? "ascending" : "descending");
    const text = row => row.cells[column]?.textContent.trim() || "";
    const rows = [...body.rows].sort((a, b) => text(a).localeCompare(text(b), undefined, { numeric: true }));
    if (!up) rows.reverse();
    body.append(...rows);
  });
})();
