"""Assemble or verify the offline notices served with Todo and included in APKs."""

import argparse
from pathlib import Path
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
ANDROID = ROOT / "android/app/src/main/assets/licenses.txt"
WEB = ROOT / "web/licenses.txt"


def read(path):
    return (ROOT / path).read_text(encoding="utf-8").strip("\n")


def notices():
    project = "Todo and the original design-0 code included in this distribution"
    mit = read("LICENSE")
    icons = "Lucide and Feather icons"
    yield WEB, (
        project, mit,
        "Original website", read("web/LICENSE.upstream"),
        icons, read("web/d0/licenses/lucide-LICENSE.txt"),
    )
    yield ANDROID, (
        project, mit,
        icons, read("android/design0/vendor/licenses/lucide-LICENSE.txt"),
        """Google Material Icons (Apache License 2.0)
https://github.com/google/material-design-icons
Sull1se converted add, flag and radio_button_unchecked to Android
VectorDrawables and adapted the filled and outlined flag paths for Compose.""",
        """Android libraries (Apache License 2.0)
AndroidX by the Android Open Source Project, including Activity, Compose,
Core, DataStore, Lifecycle, Material 3, Navigation and Room
Kotlin, kotlinx.coroutines, kotlinx.serialization, atomicfu, Annotations
and Compose Multiplatform by JetBrains and contributors
Guava ListenableFuture by Google
Okio by Square and contributors
JSpecify by the JSpecify contributors
Reorderable by Calvin-LL and contributors
https://github.com/Calvin-LL/Reorderable""",
        read("android/gradle/wrapper/LICENSE"),
    )


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--write", action="store_true", help="refresh both copies")
    parser.add_argument("apks", nargs="*")
    args = parser.parse_args()
    for path, parts in notices():
        content = ("\n\n".join(parts) + "\n").encode("utf-8")
        if args.write:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(content)
        if not path.exists() or path.read_bytes() != content:
            raise SystemExit(f"Stale {path.name} in {path.parent}. Run tests/check_licenses.py --write")
    for apk in args.apks:
        with ZipFile(apk) as archive:
            if "AndroidManifest.xml" not in archive.namelist():
                raise SystemExit(f"Missing AndroidManifest.xml in {apk}")
            if "assets/licenses.txt" not in archive.namelist() or archive.read(
                "assets/licenses.txt"
            ) != ANDROID.read_bytes():
                raise SystemExit(f"Missing or stale notices in {apk}")
    print(f"License checks passed for both clients and {len(args.apks)} APK(s)")


if __name__ == "__main__":
    main()
