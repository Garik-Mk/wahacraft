#!/usr/bin/env python3
"""Package the standalone bootstrap, without game files or credentials."""
import argparse
import hashlib
import re
from pathlib import Path
from zipfile import ZIP_DEFLATED, ZipFile


def package(repository: Path, output: Path, branch: str) -> Path:
    if not re.fullmatch(r"[A-Za-z0-9][A-Za-z0-9._/-]*", branch) or ".." in branch:
        raise ValueError("Invalid Git branch for a Windows command line")
    output.mkdir(parents=True, exist_ok=True)
    archive = output / "Wahacraft-Installer-Windows.zip"
    entry_point = (repository / "Install-Wahacraft.cmd").read_bytes()
    marker = b'Install.ps1" %*'
    if entry_point.count(marker) != 1:
        raise ValueError("Installer CMD format changed; check how to pin the branch")
    entry_point = entry_point.replace(marker, f'Install.ps1" -Branch {branch} %*'.encode("ascii"))
    instructions = (
        "Wahacraft Installer & Launcher\r\n"
        "\r\n"
        "1. Extract the whole ZIP into a temporary folder.\r\n"
        "2. Double-click Install-Wahacraft.cmd.\r\n"
        f"3. The installer clones branch {branch} automatically.\r\n"
        "4. Select the destination and optionally sign in to GitHub in your browser.\r\n"
        "5. Use the Wahacraft desktop shortcut to play and check updates.\r\n"
        "\r\n"
        "This is a small bootstrap, not a bundled game or standalone EXE.\r\n"
        "Internet access and Windows 10/11 are required for initial setup.\r\n"
        "For the preview, use a separate folder and back up important worlds.\r\n"
        "Full instructions in Russian: docs/windows-launcher.md\r\n"
    )
    source_files = (
        "tools/windows/Common.ps1",
        "tools/windows/Install.ps1",
        "docs/windows-launcher.md",
    )
    with ZipFile(archive, "w", compression=ZIP_DEFLATED) as bundle:
        bundle.writestr("Install-Wahacraft.cmd", entry_point)
        bundle.writestr("README.txt", instructions)
        for name in source_files:
            bundle.write(repository / name, name)
    with ZipFile(archive) as bundle:
        if bundle.testzip() is not None:
            raise RuntimeError("Installer ZIP failed its integrity check")
        expected = {"Install-Wahacraft.cmd", "README.txt", *source_files}
        if set(bundle.namelist()) != expected:
            raise RuntimeError("Unexpected installer contents")
        if f"-Branch {branch}".encode("ascii") not in bundle.read("Install-Wahacraft.cmd"):
            raise RuntimeError("Installer branch not configured")
    digest = hashlib.sha256(archive.read_bytes()).hexdigest()
    (output / f"{archive.name}.sha256").write_text(
        f"{digest}  {archive.name}\n", encoding="ascii"
    )
    return archive


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--branch", default="main")
    parser.add_argument("--output", type=Path, required=True)
    args = parser.parse_args()
    root = Path(__file__).resolve().parents[2]
    path = package(root, args.output, args.branch)
    print(path)
