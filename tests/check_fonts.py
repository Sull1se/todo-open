"""Check client sources and, if supplied, the actual packaged APKs."""

from pathlib import Path
import re
import sys
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
FONT = re.compile(r"(?:^|/)res/font(?:-[^/]*)?/|\.(?:[ot]tf|[ot]tc|woff2?|eot|pfa|pfb)$", re.I)
REFERENCE = re.compile(r"@font-face\b|@font/|\bR\.font\.|data:font/|fonts\.googleapis\.com", re.I)
MAGIC = {b"OTTO", b"ttcf", b"wOFF", b"wOF2"}


def has_font_header(data):
    if data[:4] in MAGIC:
        return True
    # A TrueType sfnt starts with a version followed by a nonzero table count.
    return data[:4] in {b"\0\1\0\0", b"true", b"typ1"} and 0 < int.from_bytes(data[4:6], "big") < 4096


def source_issues():
    for name in ("android", "web", "cloud-template"):
        for path in (ROOT / name).rglob("*"):
            relative = path.relative_to(ROOT)
            if set(relative.parts) & {"node_modules", "build", ".gradle", ".git", "data"}:
                continue
            if path.is_symlink() or not path.is_file():
                continue
            if FONT.search(relative.as_posix()):
                yield str(relative)
            elif path.suffix in {".kt", ".xml", ".html", ".css", ".mjs", ".js"}:
                if REFERENCE.search(path.read_text(encoding="utf-8")):
                    yield str(relative)


def apk_issues(path):
    with ZipFile(path) as archive:
        if "AndroidManifest.xml" not in archive.namelist():
            raise ValueError(f"{path} has no AndroidManifest.xml")
        for info in archive.infolist():
            if info.is_dir():
                continue
            with archive.open(info) as entry:
                if FONT.search(info.filename) or has_font_header(entry.read(12)):
                    yield f"{path}!{info.filename}"


if __name__ == "__main__":
    issues = list(source_issues())
    for apk in sys.argv[1:]:
        issues.extend(apk_issues(apk))
    if issues:
        sys.exit("Unexpected fonts or font loaders\n" + "\n".join(issues))
    print(f"Font check passed for client sources and {len(sys.argv) - 1} APK(s)")
