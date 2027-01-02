import os, hashlib
base = os.path.join(os.path.dirname(os.path.abspath(__file__)), "src/main/assets")
lines = []
for root, _, files in os.walk(os.path.join(base, "report")):
    for f in sorted(files):
        if f == "manifest.txt": continue
        rel = os.path.relpath(os.path.join(root, f), base).replace(os.sep, "/")
        h = hashlib.md5(open(os.path.join(root, f), "rb").read()).hexdigest()
        lines.append(f"{rel}\t{h}")
open(os.path.join(base, "report/manifest.txt"), "w", encoding="utf-8").write("\n".join(lines) + "\n")
print(f"manifest: {len(lines)} files")
