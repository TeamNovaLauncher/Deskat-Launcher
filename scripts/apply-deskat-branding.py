#!/usr/bin/env python3
"""Apply the Deskat application ID and user-facing brand to the Android source tree.

This script deliberately leaves Java/Kotlin package names and upstream copyright
headers intact. It is safe to run repeatedly.
"""
from pathlib import Path
import re
import sys

if len(sys.argv) != 2:
    raise SystemExit("Usage: apply-deskat-branding.py <android-source-root>")

root = Path(sys.argv[1]).resolve()
repo_root = Path(__file__).resolve().parents[1]
gradle_file = root / "FCL" / "build.gradle.kts"
strings_dir = root / "FCL" / "src" / "main" / "res"
manifest_file = root / "FCL" / "src" / "main" / "AndroidManifest.xml"
icon_source = repo_root / "branding" / "deskat-icon.png"

if not icon_source.is_file():
    raise SystemExit(f"Missing supplied Deskat icon: {icon_source}")

# Use the same supplied artwork for the Android launcher icon and the in-app
# launcher identity image. Keep the upstream adaptive-icon resources untouched.
from shutil import copyfile
drawable_dir = strings_dir / "drawable"
drawable_dir.mkdir(parents=True, exist_ok=True)
copyfile(icon_source, drawable_dir / "deskat_launcher_icon.png")
# The upstream adaptive icon XML also references this foreground resource.
# Keep it present so Android resource linking succeeds after branding.
copyfile(icon_source, drawable_dir / "deskat_launcher_icon_foreground.png")
app_icon = strings_dir / "drawable" / "img_app.png"
copyfile(icon_source, app_icon)

if not manifest_file.is_file():
    raise SystemExit("AndroidManifest.xml is missing; refusing to build with an unknown app icon")
manifest = manifest_file.read_text(encoding="utf-8")
manifest = re.sub(r'android:icon="@[^"]+"', 'android:icon="@drawable/deskat_launcher_icon"', manifest, count=1)
manifest = re.sub(r'android:roundIcon="@[^"]+"', 'android:roundIcon="@drawable/deskat_launcher_icon"', manifest, count=1)
manifest_file.write_text(manifest, encoding="utf-8")

# Replace legacy launcher artwork in splash screens, notifications and other
# app-owned resource references, not just the launcher manifest attributes.
for source_file in (root / "FCL" / "src" / "main").rglob("*"):
    if source_file.suffix not in {".xml", ".kt", ".java"} or not source_file.is_file():
        continue
    text = source_file.read_text(encoding="utf-8")
    updated = text.replace("@mipmap/ic_launcher_foreground", "@drawable/deskat_launcher_icon")
    updated = updated.replace("@mipmap/ic_launcher_round", "@drawable/deskat_launcher_icon")
    updated = updated.replace("@mipmap/ic_launcher", "@drawable/deskat_launcher_icon")
    updated = updated.replace("R.mipmap.ic_launcher_foreground", "R.drawable.deskat_launcher_icon")
    updated = updated.replace("R.mipmap.ic_launcher_round", "R.drawable.deskat_launcher_icon")
    updated = updated.replace("R.mipmap.ic_launcher", "R.drawable.deskat_launcher_icon")
    if updated != text:
        source_file.write_text(updated, encoding="utf-8")

if not gradle_file.is_file() or not strings_dir.is_dir():
    raise SystemExit(f"{root} does not look like the Android launcher source tree")

gradle = gradle_file.read_text(encoding="utf-8")
old_id = 'applicationId = "com.tungsten.fcl"'
new_id = 'applicationId = "com.deskat.deskatlauncher"'
if new_id not in gradle:
    if old_id not in gradle:
        raise SystemExit("Could not locate the expected applicationId; refusing an unsafe patch")
    gradle = gradle.replace(old_id, new_id, 1)

gradle = gradle.replace('applicationIdSuffix = ".debug"', 'applicationIdSuffix = ""')
gradle = gradle.replace(
    'resValue("string", "file_browser_provider", "com.tungsten.fcl.debug.provider")',
    'resValue("string", "file_browser_provider", "com.deskat.deskatlauncher.provider")',
)
gradle_file.write_text(gradle, encoding="utf-8")

for strings_file in strings_dir.glob("values*/strings.xml"):
    content = strings_file.read_text(encoding="utf-8")
    content = re.sub(
        r'(<string\s+name="app_name"[^>]*>).*?(</string>)',
        r'\1Deskat Launcher\2',
        content,
        count=1,
        flags=re.DOTALL,
    )
    content = re.sub(
        r'(<string\s+name="about_launcher"[^>]*>).*?(</string>)',
        r'\1Deskat Launcher\2',
        content,
        count=1,
        flags=re.DOTALL,
    )
    content = content.replace("Fold Craft Launcher", "Deskat Launcher")
    content = content.replace("FCL requires", "Deskat Launcher requires")
    if strings_file.parent.name == "values":
        content = re.sub(
            r'(<string\s+name="about_desc"[^>]*>).*?(</string>)',
            r'\1Deskat Launcher is an independently maintained modified build. '
            r'Original launcher and contributor notices are retained in the third-party notices. '
            r'This program is distributed under GPL-3.0 and comes without warranty.\2',
            content,
            count=1,
            flags=re.DOTALL,
        )
    strings_file.write_text(content, encoding="utf-8")

print("Deskat branding applied.")
