// PROTOTYPE switcher: cycles the three layers-page variants. Delete with the prototype.
(function () {
  const variants = [["A", "Two stacks", "layers-a"], ["B", "Follow a button down", "layers-b"], ["C", "Your build file, swapped", "layers-c"], ["D", "Merged: A + C", "layers-d"]];
  function current() {
    const m = location.pathname.match(/layers-([abcd])\/?$/);
    return m ? "abcd".indexOf(m[1]) : -1;
  }
  function go(i) {
    const n = variants.length, v = variants[((i % n) + n) % n];
    location.href = location.pathname.replace(/layers-[abcd]\/?$/, v[2] + "/") + "?variant=" + v[0];
  }
  function mount() {
    const i = current();
    if (i < 0 || document.getElementById("proto-switcher")) return;
    const bar = document.createElement("div");
    bar.id = "proto-switcher";
    bar.innerHTML = '<button aria-label="previous">←</button><span>PROTOTYPE · ' + variants[i][0] + " (" + variants[i][1] + ')</span><button aria-label="next">→</button>';
    bar.children[0].onclick = () => go(i - 1);
    bar.children[2].onclick = () => go(i + 1);
    document.body.appendChild(bar);
  }
  document.addEventListener("keydown", (e) => {
    const t = e.target;
    if (t.closest && t.closest("input, textarea, [contenteditable]")) return;
    const i = current();
    if (i < 0) return;
    if (e.key === "ArrowLeft") go(i - 1);
    if (e.key === "ArrowRight") go(i + 1);
  });
  // Honour ?variant= on any layers page.
  const want = new URLSearchParams(location.search).get("variant");
  const wi = want ? "ABCD".indexOf(want.toUpperCase()) : -1;
  if (wi >= 0 && current() >= 0 && wi !== current()) go(wi);
  if (document.readyState === "loading") document.addEventListener("DOMContentLoaded", mount); else mount();
  if (window.document$) window.document$.subscribe(() => { const b = document.getElementById("proto-switcher"); if (b) b.remove(); mount(); });
})();
