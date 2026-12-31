"""Copia nel sito le schermate dell'app che usa: python3 strumenti/immagini-sito.py [cartella]

Senza cartella le prende dal ramo "schermate" (o da quello indicato con --ramo). Serve Pillow.
"""
import io, subprocess, sys
from pathlib import Path
from PIL import Image

NAMES = "verifica sfida serie ripasso esame laboratorio passi crea profilo qr risultati".split()
OUT = Path(__file__).parent.parent / "site" / "immagini"; OUT.mkdir(exist_ok=True)
args = sys.argv[1:]
branch = args[args.index("--ramo") + 1] if "--ramo" in args else "schermate"
folder = None if not args or args[0] == "--ramo" else Path(args[0])
if not folder: subprocess.run(["git", "fetch", "-q", "origin", branch], check=True)
for language in ("it", "en"):
    for name in NAMES:
        file = f"sito-{language}-{name}.png"
        data = (folder / file).read_bytes() if folder else subprocess.run(["git", "show", f"FETCH_HEAD:{file}"], check=True, capture_output=True).stdout
        Image.open(io.BytesIO(data)).convert("RGB").save(OUT / f"{language}-{name}.webp", quality=88, method=6)
print(f"{len(NAMES) * 2} immagini, {sum(f.stat().st_size for f in OUT.glob('*.webp')) // 1024} KB")
