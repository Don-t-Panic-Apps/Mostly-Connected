"""Disegna l'immagine che compare quando si condivide il sito: python3 strumenti/immagine-social.py

Serve Playwright con Chromium. Logo, Ed e caratteri sono quelli del sito.
"""
from pathlib import Path
from playwright.sync_api import sync_playwright

SITE = Path(__file__).resolve().parent.parent / "site"
TEXTS = {"it": "Costruisci reti.<br>Scopri come funzionano.", "en": "Build networks.<br>Find out how they work."}
PAGE = """<!DOCTYPE html><html><head><meta charset="utf-8"><link rel="stylesheet" href="stile.css"><style>
body{{width:1200px;height:630px;overflow:hidden;background:#153f3e;color:#f8f1e7;position:relative;--ink:#f8f1e7;--main:#8bc9c0}}
.nome{{position:absolute;left:72px;top:64px;display:flex;align-items:center;gap:20px;font:800 44px Figtree}}.nome svg{{width:76px;height:76px}}
h1{{position:absolute;left:72px;top:232px;font-size:68px;line-height:1.08;width:640px}}p{{position:absolute;left:72px;bottom:66px;font:500 27px Figtree;color:#8bc9c0;max-width:none}}
.rete{{position:absolute;inset:0;width:1200px;height:630px}}#ed{{position:absolute;left:738px;top:118px;width:410px;height:410px}}
</style></head><body><svg class="rete" viewBox="0 0 1200 630"></svg><div class="nome"><svg id="logo"></svg>Mostly Connected</div><h1>{title}</h1><p>A mostly harmless journey through Network Science.</p><svg id="ed"></svg>
<script src="ed.js"></script><script>
logo(document.getElementById('logo'));mascotte(document.getElementById('ed'),'hello');
const P=[[943,318],[772,70],[1010,52],[1148,150],[1160,420],[1040,572],[838,566],[706,452],[700,236]],E=[[0,1],[0,2],[0,3],[0,4],[0,5],[0,6],[0,7],[0,8],[1,2],[2,3],[4,5],[6,7],[8,1],[3,4]];
document.querySelector('.rete').innerHTML=E.map(([a,b])=>`<path d="M${{P[a]}}L${{P[b]}}" stroke="#8bc9c0" stroke-opacity="${{a?.45:.8}}" stroke-width="5" stroke-linecap="round"/>`).join('')+P.slice(1).map(([x,y],i)=>`<circle cx="${{x}}" cy="${{y}}" r="${{[17,22,17,23,18,24,18,20][i]}}" fill="#f8f1e7"/>`).join('');
</script></body></html>"""

with sync_playwright() as p:
    browser = p.chromium.launch()
    page = browser.new_context(viewport={"width": 1200, "height": 630}, reduced_motion="reduce", color_scheme="light").new_page()
    source = SITE / "_social.html"
    try:
        for language, title in TEXTS.items():
            source.write_text(PAGE.format(title=title), "utf8")
            page.goto(source.as_uri()); page.evaluate("document.fonts.ready"); page.wait_for_timeout(400)
            page.screenshot(path=SITE / "immagini" / f"social-{language}.png")
    finally:
        source.unlink(missing_ok=True); browser.close()
