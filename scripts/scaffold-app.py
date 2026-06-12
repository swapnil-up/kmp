#!/usr/bin/env python3
"""Scaffold a new KMP app from the template."""

import argparse
import re
import shutil
import sys
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parent.parent
TEMPLATE_DIR = REPO_ROOT / "template"
SETTINGS_FILE = REPO_ROOT / "settings.gradle.kts"


def to_camel(name: str) -> str:
    return "".join(word.capitalize() for word in re.split(r"[-_]", name))


def main() -> None:
    parser = argparse.ArgumentParser(description="Scaffold a new KMP app")
    parser.add_argument("name", help="app name (e.g. 'my-app' -> app-my-app)")
    parser.add_argument("--package", help="package name (e.g. 'com.myapp')")
    args = parser.parse_args()

    raw = args.name
    app_dir = raw if raw.startswith("app-") else f"app-{raw}"
    app_path = REPO_ROOT / app_dir

    if app_path.exists():
        print(f"Error: {app_path} already exists")
        sys.exit(1)

    if args.package:
        package = args.package
    else:
        slug = re.sub(r"[^a-z0-9]", "", raw.lower().replace("app-", ""))
        package = f"com.kmp.{slug}"

    namespace = f"{package}.shared"
    framework_base = f"{to_camel(raw)}Shared"

    shutil.copytree(TEMPLATE_DIR, app_path)
    print(f"Created {app_path}/")

    # shared/build.gradle.kts
    shared_build = app_path / "shared" / "build.gradle.kts"
    if shared_build.exists():
        content = shared_build.read_text()
        content = content.replace("com.kmp.template.shared", namespace)
        content = content.replace("TemplateShared", framework_base)
        shared_build.write_text(content)
        print(f"  namespace -> {namespace}")
        print(f"  baseName  -> {framework_base}")

    # androidApp/build.gradle.kts
    android_build = app_path / "androidApp" / "build.gradle.kts"
    if android_build.exists():
        content = android_build.read_text()
        content = content.replace("com.kmp.template", package)
        android_build.write_text(content)
        print(f"  android namespace / applicationId -> {package}")

    # settings.gradle.kts
    settings_content = SETTINGS_FILE.read_text()
    shared_line = f'include(":{app_dir}:shared")'
    android_line = f'include(":{app_dir}:androidApp")'

    if shared_line not in settings_content:
        lines = settings_content.split("\n")
        last_app_idx = -1
        core_start = len(lines)

        for i, line in enumerate(lines):
            if line.strip().startswith('include(":app-') and ':androidApp")' in line:
                last_app_idx = i
            if line.strip().startswith('include(":core:') and core_start == len(lines):
                core_start = i

        insert_at = core_start if last_app_idx < 0 else last_app_idx + 1
        lines.insert(insert_at, shared_line)
        lines.insert(insert_at + 1, android_line)
        SETTINGS_FILE.write_text("\n".join(lines))
        print(f"  registered in settings.gradle.kts")

    print()
    print("Next steps:")
    print(f"  1. Add core dependencies in {app_dir}/shared/build.gradle.kts")
    print(f"  2. Write features under {app_dir}/shared/src/commonMain/")
    print(f"  3. Set up iosApp Xcode project if needed")
    print(f"  4. Build: ./gradlew :{app_dir}:androidApp:assembleDebug")


if __name__ == "__main__":
    main()
