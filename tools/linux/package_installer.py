#!/usr/bin/env python3
"""Build the portable Linux bootstrap (no Minecraft or credentials)."""
import argparse
import hashlib
import io
from pathlib import Path
import re
import tarfile


def package(repository, output, branch):
    if not re.fullmatch(r"[A-Za-z0-9][A-Za-z0-9._/-]*", branch) or ".." in branch:
        raise ValueError("Invalid branch for installer")
    output.mkdir(parents=True, exist_ok=True)
    archive = output/"Wahacraft-Installer-Linux.tar.gz"
    entry = (repository/"Install-Wahacraft.sh").read_bytes()
    marker = b'install "$@"'
    if entry.count(marker) != 1:
        raise ValueError("Installer entry point format changed")
    entry = entry.replace(marker, f'install --branch {branch} "$@"'.encode("ascii"))
    instructions = (
        "Wahacraft Installer & Launcher (Linux)\n\n"
        "1. Extract the complete archive into a temporary directory.\n"
        "2. Open a terminal in that directory and run: bash Install-Wahacraft.sh\n"
        f"3. The installer clones branch {branch} automatically.\n"
        "4. Select the destination and optionally authenticate on GitHub.\n"
        "5. Use the Wahacraft application-menu entry or Launch-Wahacraft.sh.\n"
        "Python 3.8+, internet access, and a graphical Linux session for Minecraft are required.\n"
        "Back up important worlds before testing new versions.\n"
        "Full instructions: docs/linux-launcher.md\n"
    ).encode()
    files = {
        "Install-Wahacraft.sh": (entry,0o755),
        "README.txt": (instructions,0o644),
        "tools/linux/launcher.py": ((repository/"tools/linux/launcher.py").read_bytes(),0o644),
        "docs/linux-launcher.md": ((repository/"docs/linux-launcher.md").read_bytes(),0o644),
    }
    with tarfile.open(archive,"w:gz") as bundle:
        for name,(data,mode) in files.items():
            item=tarfile.TarInfo(name)
            item.size=len(data)
            item.mode=mode
            bundle.addfile(item,io.BytesIO(data))
    with tarfile.open(archive,"r:gz") as bundle:
        if set(bundle.getnames()) != set(files):
            raise RuntimeError("Unexpected installer contents")
        for name,(data,_) in files.items():
            if bundle.extractfile(name).read()!=data:
                raise RuntimeError(f"Installer entry failed integrity check: {name}")
    digest=hashlib.sha256(archive.read_bytes()).hexdigest()
    (output/(archive.name+".sha256")).write_text(f"{digest}  {archive.name}\n",encoding="ascii")
    return archive


if __name__=="__main__":
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--branch",default="main")
    parser.add_argument("--output",type=Path,required=True)
    args=parser.parse_args()
    print(package(Path(__file__).resolve().parents[2],args.output,args.branch))
