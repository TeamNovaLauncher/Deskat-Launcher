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
gradle_file = root / "FCL" / "build.gradle.kts"
strings_dir = root / "FCL" / "src" / "main" / "res"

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
