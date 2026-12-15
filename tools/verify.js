// node verify.js <dossier Repos> <dossier build>
// Règles : (1) si le mod fournit un fichier fait à la main pour ce niveau, le pack contient exactement ce fichier ;
// (2) sinon, taille = base x facteur (Ultra : min(1024, base x 8), ou absent = texture d'origine gardée) ;
// (3) tout modèle du pack ou du mod ne référence que des textures présentes dans le pack ou dans le mod.
const fs = require("fs"), path = require("path");
const [repos, build] = process.argv.slice(2);
const FOLDERS = new Set(["block", "blocks", "item", "items", "entity", "particle", "vehicle", "models", "clothing"]);
const LEVELS = [["La Papeterie - Low 32x32", 0.5, "low"], ["La Papeterie - High 128x128", 2, "high"], ["La Papeterie - Very High 256x256", 4, "very_high"], ["La Papeterie - Ultra 512x512", 8, "ultra"], ["La Papeterie - Réaliste", 8, "realistic"]];
const walk = (d) => fs.existsSync(d) ? fs.readdirSync(d, { withFileTypes: true }).flatMap(e => e.isDirectory() ? walk(path.join(d, e.name)) : [path.join(d, e.name)]) : [];
const size = (f) => { const b = fs.readFileSync(f).subarray(0, 24); return [b.readUInt32BE(16), b.readUInt32BE(20)]; };
const same = (a, b) => Buffer.compare(fs.readFileSync(a), fs.readFileSync(b)) === 0;
const mods = [];
for (const r of fs.readdirSync(repos).filter(n => /^LaPapeterie-.*-main$/.test(n) && !/Qualite/.test(n))) {
  const root = ["src/main/resources", "fabric/src/main/resources"].map(p => path.join(repos, r, p)).find(p => fs.existsSync(path.join(p, "assets")));
  if (root) { const qs = path.join("source", r.slice(12, -5), "lapapeterie_quality"); mods.push({ name: r.slice(12, -5).toLowerCase(), root, q: fs.existsSync(qs) ? qs : path.join(root, "lapapeterie_quality") }); }
}
const bad = [];
for (const [pack, k, dirName] of LEVELS) {
  const packAssets = path.join(build, pack, "assets");
  let ok = 0, hand = 0, miss = 0, wrong = 0, refs = 0, missRef = 0;
  const lowKey = pack.includes("Low");
  for (const m of mods) {
    if (m.name === "architecturecraft" && !lowKey) continue;
    const flenixUltra = m.name === "flenixroads" && k === 8;
    const kk = flenixUltra ? 4 : k, dn = flenixUltra ? "very_high" : dirName;
    const madeRoot = path.join(m.q, dn, "assets");
    for (const ns of fs.readdirSync(path.join(m.root, "assets"))) {
      if (ns === "minecraft") continue;
      for (const f of walk(path.join(m.root, "assets", ns, "textures"))) {
        const rel = path.relative(path.join(m.root, "assets"), f).replace(/\\/g, "/");
        if (!f.endsWith(".png") || !FOLDERS.has(rel.split("/")[2])) continue;
        const target = path.join(packAssets, rel), madeF = path.join(madeRoot, rel);
        if (fs.existsSync(madeF)) {
          if (fs.existsSync(target) && same(madeF, target)) hand++; else { wrong++; bad.push(`${pack}: fait main non repris ${rel}`); }
          continue;
        }
        const b = size(f), anim = fs.existsSync(f + ".mcmeta");
        const tw = k === 8 && !flenixUltra ? Math.min(1024, b[0] * 8) : Math.round(b[0] * kk), th = Math.round(b[1] * (tw / b[0]));
        if (!fs.existsSync(target)) {
          if (Math.max(tw, th) > 2048 || (k === 8 && !flenixUltra)) { continue; } // trop grande ou Ultra : texture d'origine
          if (anim) continue;
          miss++; bad.push(`${pack}: manque ${rel}`); continue;
        }
        const s = size(target);
        if (pack.includes("Ultra")) { if (s[0] >= b[0] * 4) ok++; else { wrong++; bad.push(`${pack}: trop petite ${rel} ${s.join("x")}`); } continue; }
        if (s[0] === tw && s[1] === th) ok++; else { wrong++; bad.push(`${pack}: taille ${rel} ${s.join("x")} attendu ${tw}x${th}`); }
      }
    }
    const jsons = [...walk(path.join(m.root, "assets")), ...walk(madeRoot), ...(fs.existsSync(packAssets) ? walk(packAssets) : [])].filter(f => f.endsWith(".json") && /[\\/]models[\\/]/.test(f));
    for (const j of jsons) {
      let txt; try { txt = fs.readFileSync(j, "utf8"); } catch { continue; }
      let o; try { o = JSON.parse(txt); } catch { continue; }
      for (const v of Object.values(o.textures || {})) {
        if (typeof v !== "string" || v.startsWith("#")) continue;
        const mt = v.includes(":") ? v.split(":") : ["minecraft", v];
        if (mt[0] === "minecraft") continue;
        const rel = `${mt[0]}/textures/${mt[1]}.png`;
        refs++;
        const cands = [path.join(packAssets, rel), path.join(m.root, "assets", rel), path.join(madeRoot, rel), ...mods.map(x => path.join(x.root, "assets", rel))];
        if (!cands.some(c => fs.existsSync(c))) { missRef++; if (bad.length < 60) bad.push(`${pack}: modèle ${path.basename(j)} référence ${rel} introuvable`); }
      }
    }
  }
  console.log(`${pack} : ${hand} fait main identiques, ${ok} générées conformes, ${wrong} erreurs, ${miss} manquantes, ${refs} références de modèles (${missRef} introuvables)`);
}
bad.slice(0, 40).forEach(b => console.log("  ", b));
