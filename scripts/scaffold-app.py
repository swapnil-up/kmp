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

OLD_PACKAGE = "com.kmp.template"
OLD_PACKAGE_PATH = OLD_PACKAGE.replace(".", "/")


def to_camel(name: str) -> str:
    return "".join(word.capitalize() for word in re.split(r"[-_]", name))


def to_display_label(name: str) -> str:
    """Convert 'my-app' or 'my_app' to 'My App'."""
    parts = re.split(r"[-_]", name.replace("app-", ""))
    return " ".join(word.capitalize() for word in parts)


def to_project_accessor(name: str) -> str:
    """Convert 'app-my-fix' to 'appMyFix' for Gradle typesafe accessors."""
    parts = re.split(r"[-_]", name)
    return parts[0].lower() + "".join(p[0].upper() + p[1:] if p else "" for p in parts[1:])


def main() -> None:
    parser = argparse.ArgumentParser(description="Scaffold a new KMP app")
    parser.add_argument("name", help="app name (e.g. 'my-app' -> app-my-app)")
    parser.add_argument("--package", help="package name (e.g. 'com.myapp')")
    args = parser.parse_args()

    raw = args.name
    app_dir = raw if raw.startswith("app-") else f"app-{raw}"
    app_path = REPO_ROOT / app_dir
    slug = re.sub(r"^app-", "", app_dir)

    if app_path.exists():
        print(f"Error: {app_path} already exists")
        sys.exit(1)

    if args.package:
        package = args.package
    else:
        safe_slug = re.sub(r"[^a-z0-9]", "", slug.lower())
        package = f"com.kmp.{safe_slug}"

    namespace = f"{package}.shared"
    framework_base = f"{to_camel(slug)}Shared"
    display_label = to_display_label(slug)

    shutil.copytree(TEMPLATE_DIR, app_path)
    print(f"Created {app_path}/")

    new_package_path = package.replace(".", "/")

    # ---- Fix .kt source files: move to correct package path + update declarations ----
    for kt_file in sorted(app_path.rglob("*.kt")):
        content = kt_file.read_text()
        content = content.replace(f"package {OLD_PACKAGE}", f"package {package}")

        old_path_str = OLD_PACKAGE_PATH
        if old_path_str in str(kt_file):
            new_path = Path(str(kt_file).replace(old_path_str, new_package_path))
            new_path.parent.mkdir(parents=True, exist_ok=True)
            new_path.write_text(content)
            kt_file.unlink()
            print(f"  moved {new_path.relative_to(app_path)}")
        else:
            kt_file.write_text(content)
            print(f"  updated {kt_file.relative_to(app_path)}")

    # ---- Remove stale old-package directories ----
    for source_root in [
        "shared/src/commonMain/kotlin",
        "shared/src/iosMain/kotlin",
        "androidApp/src/main/java",
    ]:
        stale_dir = app_path / source_root / OLD_PACKAGE_PATH
        if stale_dir.exists():
            shutil.rmtree(stale_dir)
            print(f"  removed stale {stale_dir.relative_to(app_path)}/")
            # Clean empty parent dirs upward
            parts = OLD_PACKAGE_PATH.split("/")
            for i in range(len(parts) - 1, 0, -1):
                parent = app_path / source_root / "/".join(parts[:i])
                if parent.exists() and not any(parent.iterdir()):
                    parent.rmdir()
                    print(f"  removed empty {parent.relative_to(app_path)}/")

    # ---- shared/build.gradle.kts ----
    shared_build = app_path / "shared" / "build.gradle.kts"
    if shared_build.exists():
        content = shared_build.read_text()
        content = content.replace(f"{OLD_PACKAGE}.shared", namespace)
        content = content.replace("TemplateShared", framework_base)
        shared_build.write_text(content)
        print(f"  namespace -> {namespace}")
        print(f"  baseName  -> {framework_base}")

    # ---- androidApp/build.gradle.kts ----
    android_build = app_path / "androidApp" / "build.gradle.kts"
    if android_build.exists():
        content = android_build.read_text()
        content = content.replace(OLD_PACKAGE, package)
        content = content.replace("projects.template.shared", f"projects.{to_project_accessor(app_dir)}.shared")
        android_build.write_text(content)
        print(f"  android namespace / applicationId -> {package}")

    # ---- AndroidManifest.xml ----
    manifest = app_path / "androidApp" / "src" / "main" / "AndroidManifest.xml"
    if manifest.exists():
        content = manifest.read_text()
        content = content.replace('android:label="Template"', f'android:label="{display_label}"')
        manifest.write_text(content)
        print(f"  app label -> {display_label}")

    # ---- settings.gradle.kts ----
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
