// Slot cycling and tooltips, card hover areas and scrolling lists, picture zoom, sortable tables. Everything listens on the document, so it keeps working
// when the theme swaps page content without a reload.
(() => {
  const tip = document.createElement("div");
  tip.id = "mcr-tip";
  let step = 0;
  let held = null; // the panel under the pointer stands still, as in JEI

  const alternatives = slot => slot.mcr || (slot.mcr = JSON.parse(slot.dataset.alts));
  const current = slot => alternatives(slot)[(slot.mcrAt || 0) % alternatives(slot).length];

  // Hover texts and hover areas of every card (one file), fetched when a panel is first on the page.
  let table = null;
  const load = () => {
    const panel = document.querySelector(".mcr-panel");
    if (table || !panel) return;
    table = fetch(panel.dataset.tips).then(r => r.json()).then(data => {
      table = data;
      for (const p of document.querySelectorAll(".mcr-panel")) draw(p, true);
    }).catch(() => { table = { tips: [], areas: [] }; });
  };

  const plain = lines => lines.map(line => line.map(r => typeof r === "string" ? r : r[0]).join("")).join("\n");

  // A panel shows one look (picture and hover boxes) of its card: seq[scroll position][cycle step], the same step the slots use.
  const look = panel => {
    const seq = panel.mcrSeq || (panel.mcrSeq = JSON.parse(panel.dataset.seq));
    const row = seq[Math.min(panel.mcrScroll || 0, seq.length - 1)];
    return row[(panel.mcrStep || 0) % row.length];
  };
  const draw = (panel, again) => {
    const looks = panel.mcrLooks || (panel.mcrLooks = JSON.parse(panel.dataset.looks));
    const at = look(panel);
    if (at === panel.mcrLook && !again) return;
    panel.mcrLook = at;
    const [source, area] = looks[at];
    const back = panel.querySelector(".mcr-back");
    if (back.getAttribute("src") !== source) back.src = source;
    if (!table || !table.areas) return;
    const zoom = +panel.dataset.zoom, boxes = panel.querySelector(".mcr-hots");
    boxes.textContent = "";
    // Another look may reach lower than the trimmed picture: its boxes stop at the panel's edge.
    for (const [x, y, w, h0, t] of table.areas[area]) {
      const h = Math.min(h0, panel.clientHeight / zoom - y);
      if (h <= 0) continue;
      const box = document.createElement("i");
      box.className = "mcr-hot";
      box.setAttribute("role", "img");
      box.setAttribute("aria-label", plain(table.tips[t]));
      box.dataset.t = t;
      box.style.cssText = `left:${x * zoom}px;top:${y * zoom}px;width:${w * zoom}px;height:${h * zoom}px`;
      boxes.appendChild(box);
    }
  };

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
    for (const panel of document.querySelectorAll(".mcr-panel")) {
      if (panel === held) continue;
      panel.mcrStep = step;
      draw(panel);
    }
  }, 1000);

  // Styled lines into the tip: a run is plain text or [text, colour hex, flags (1 bold, 2 italic, 4 underline, 8 strike)].
  const fill = (lines, first) => {
    tip.textContent = "";
    if (first) lines = [[first], ...lines];
    for (const line of lines) {
      const row = document.createElement("div");
      row.style.minHeight = "1.35em";
      for (const run of line) {
        const [text, colour, flags] = typeof run === "string" ? [run, "", 0] : run;
        const span = document.createElement("span");
        span.textContent = text;
        if (colour) span.style.color = `#${colour}`;
        if (flags & 1) span.style.fontWeight = "bold";
        if (flags & 2) span.style.fontStyle = "italic";
        span.style.textDecoration = [flags & 4 ? "underline" : "", flags & 8 ? "line-through" : ""].join(" ").trim();
        row.appendChild(span);
      }
      tip.appendChild(row);
    }
  };

  const show = event => {
    const slot = event.target.closest?.(".mcr-slot");
    const hot = event.target.closest?.(".mcr-hot");
    const panel = event.target.closest?.(".mcr-panel") || null;
    if (panel && panel !== held) load();
    held = panel;
    const texts = table && table.tips;
    if (!(slot || hot && texts)) {
      tip.style.display = "none";
      return;
    }
    if (!tip.isConnected) document.body.appendChild(tip);
    if (slot) {
      const [name, , , amount] = current(slot);
      fill(slot.dataset.tip && texts ? texts[slot.dataset.tip] : [], amount > 1 ? `${name} × ${amount}` : name);
    } else {
      fill(texts[hot.dataset.t]);
    }
    tip.style.display = "block";
    const left = Math.min(event.clientX + 14, window.innerWidth - tip.offsetWidth - 6);
    tip.style.left = `${Math.max(6, left)}px`;
    tip.style.top = `${Math.max(6, event.clientY - 34)}px`;
  };
  document.addEventListener("mousemove", show);
  document.addEventListener("scroll", () => { tip.style.display = "none"; held = null; }, true);
  load();

  // The wheel over a card's scrolling list moves the list, as in JEI; at either end the page scrolls on.
  document.addEventListener("wheel", event => {
    const panel = event.target.closest?.(".mcr-panel[data-scroll]");
    if (!panel) return;
    const [x, y, w, h] = panel.dataset.scroll.split(",").map(Number);
    const box = panel.getBoundingClientRect();
    const at = [event.clientX - box.left, event.clientY - box.top];
    if (at[0] < x || at[0] >= x + w || at[1] < y || at[1] >= y + h) return;
    look(panel);
    const rows = panel.mcrSeq.length;
    const next = Math.max(0, Math.min(rows - 1, (panel.mcrScroll || 0) + (event.deltaY > 0 ? 1 : -1)));
    if (next === (panel.mcrScroll || 0)) return;
    event.preventDefault();
    panel.mcrScroll = next;
    held = panel;
    draw(panel);
  }, { passive: false });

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
