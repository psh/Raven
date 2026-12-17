// PROTOTYPE: render the layers page's two diagrams to PNG, light and dark, for GitHub's view.
// Usage: PLAYWRIGHT=<dir with node_modules/playwright> node render-diagrams.mjs [url] [outdir]
import { createRequire } from "node:module";
const require = createRequire(process.env.PLAYWRIGHT + "/");
const { chromium } = require("playwright");
const url = process.argv[2] ?? "http://127.0.0.1:8000/layers-d/";
const out = process.argv[3] ?? "pages/images";
const diagrams = { "diagram-stacks": "layers-stacks", "diagram-who-draws": "layers-who-draws" };
const browser = await chromium.launch();
for (const scheme of ["light", "dark"]) {
  const page = await browser.newPage({ viewport: { width: 1280, height: 900 }, deviceScaleFactor: 2 });
  await page.goto(url);
  if (scheme === "dark") {
    await page.click('label[for="__palette_1"]');
    await page.waitForTimeout(300);
  }
  await page.waitForFunction(() => [...document.querySelectorAll("#diagram-who-draws .mermaid")].every((m) => m.getBoundingClientRect().height > 150));
  await page.waitForTimeout(500);
  await page.evaluate(() => document.getElementById("proto-switcher")?.remove());
  for (const [id, name] of Object.entries(diagrams)) {
    await page.locator("#" + id).screenshot({ path: `${out}/${name}-${scheme}.png` });
  }
  await page.close();
}
await browser.close();
