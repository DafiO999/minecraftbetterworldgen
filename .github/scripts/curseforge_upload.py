#!/usr/bin/env python3
"""Uploads the release jars in build/release/ to CurseForge.

Each jar gets a display name, the Minecraft versions it supports (read from versions/*/gradle.properties: a target with
release=true plus every target whose jar_from points at it), the NeoForge, Client and Server tags, and this version's
section of CHANGELOG.md as its changelog.

Usage:
  curseforge_upload.py --tag vX.Y.Z --dry-run             show what would be uploaded; no token or network needed
  curseforge_upload.py --tag vX.Y.Z --check               also look up every tag on CurseForge; uploads nothing
  curseforge_upload.py --tag vX.Y.Z --project <id>        upload
Options:
  --notes-out <file>   write this version's changelog section to <file> (used for the GitHub release text)
The API token is read from the CURSEFORGE_TOKEN environment variable.
"""
import argparse
import json
import os
import re
import sys
import urllib.error
import urllib.request
import uuid
from pathlib import Path

API = "https://minecraft.curseforge.com/api"
USER_AGENT = "betterworldgen-release"
ROOT = Path(__file__).resolve().parents[2]
EXTRA_TAGS = ["NeoForge", "Client", "Server"]


def read_properties(path):
    properties = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if line and not line.startswith("#") and "=" in line:
            key, value = line.split("=", 1)
            properties[key.strip()] = value.strip()
    return properties


def version_key(version):
    return [int(part) if part.isdigit() else part for part in re.split(r"[.\-]", version)]


def release_targets():
    """Maps each released jar's target label to the Minecraft versions it supports."""
    targets = {}
    for path in sorted((ROOT / "versions").glob("*/gradle.properties")):
        targets[path.parent.name] = read_properties(path)
    jars = {}
    for name, props in targets.items():
        if props.get("release") == "true":
            covered = [props["minecraft_version"]]
            covered += [other["minecraft_version"] for other in targets.values() if other.get("jar_from") == name]
            jars[props["target_label"]] = sorted(set(covered), key=version_key)
    return jars


def changelog_section(version):
    lines = (ROOT / "CHANGELOG.md").read_text(encoding="utf-8").splitlines()
    section, inside = [], False
    for line in lines:
        if line.startswith("# "):
            if inside:
                break
            inside = line[2:].strip() == version
            continue
        if inside:
            section.append(line)
    text = "\n".join(section).strip()
    if not text:
        sys.exit(f"CHANGELOG.md has no section '# {version}'.")
    return text + "\n"


def display_name(mod_name, version, minecraft_versions):
    first, last = minecraft_versions[0], minecraft_versions[-1]
    span = first if first == last else f"{first}–{last}"
    return f"{mod_name} {version} for NeoForge {span}"


def release_type(version):
    lower = version.lower()
    return "alpha" if "alpha" in lower else "beta" if "beta" in lower or "rc" in lower else "release"


def request(path, token, data=None, content_type=None):
    headers = {"X-Api-Token": token, "User-Agent": USER_AGENT}
    if content_type:
        headers["Content-Type"] = content_type
    req = urllib.request.Request(API + path, data=data, headers=headers, method="POST" if data else "GET")
    try:
        with urllib.request.urlopen(req, timeout=120) as response:
            return json.load(response)
    except urllib.error.HTTPError as error:
        sys.exit(f"CurseForge answered {error.code} for {path}: {error.read().decode(errors='replace')[:500]}")


def check_tags(token, plan):
    """Checks that CurseForge knows every tag the plan uses, so a release fails before anything is published."""
    known = {v["name"] for v in request("/game/versions", token)}
    wanted = {name for _, _, minecraft_versions in plan for name in minecraft_versions} | set(EXTRA_TAGS)
    missing = sorted(wanted - known)
    if missing:
        sys.exit("CurseForge has no tag for: " + ", ".join(missing))


def multipart(fields, file_field, file_path):
    boundary = uuid.uuid4().hex
    body = bytearray()
    for name, value in fields.items():
        body += f"--{boundary}\r\nContent-Disposition: form-data; name=\"{name}\"\r\n\r\n".encode()
        body += value.encode() + b"\r\n"
    body += (f"--{boundary}\r\nContent-Disposition: form-data; name=\"{file_field}\"; filename=\"{file_path.name}\"\r\n"
             "Content-Type: application/java-archive\r\n\r\n").encode()
    body += file_path.read_bytes() + b"\r\n" + f"--{boundary}--\r\n".encode()
    return bytes(body), f"multipart/form-data; boundary={boundary}"


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--tag", required=True, help="the release tag, vX.Y.Z")
    parser.add_argument("--project", help="CurseForge project id")
    parser.add_argument("--jars", default=str(ROOT / "build" / "release"), help="folder with the release jars")
    parser.add_argument("--notes-out", help="write this version's changelog section to this file")
    mode = parser.add_mutually_exclusive_group()
    mode.add_argument("--dry-run", action="store_true")
    mode.add_argument("--check", action="store_true")
    args = parser.parse_args()

    props = read_properties(ROOT / "gradle.properties")
    version = props["mod_version"]
    if args.tag != f"v{version}":
        sys.exit(f"Tag {args.tag} does not match mod_version {version} in gradle.properties.")
    notes = changelog_section(version)
    if args.notes_out:
        Path(args.notes_out).write_text(notes, encoding="utf-8")

    plan = []
    for label, minecraft_versions in release_targets().items():
        jar = Path(args.jars) / f"{props['mod_id']}-{version}+mc{label}.jar"
        if not jar.is_file():
            sys.exit(f"Missing {jar}. Run ./gradlew releaseJars first.")
        plan.append((jar, display_name(props["mod_name"], version, minecraft_versions), minecraft_versions))
    plan.sort(key=lambda entry: version_key(entry[2][0]))

    for jar, name, minecraft_versions in plan:
        print(f"{jar.name}: \"{name}\", {release_type(version)}, NeoForge, Client, Server, {', '.join(minecraft_versions)}")
    if args.dry_run:
        print(f"\nChangelog:\n{notes}")
        return

    token = os.environ.get("CURSEFORGE_TOKEN", "")
    if not token:
        sys.exit("CURSEFORGE_TOKEN is not set.")
    check_tags(token, plan)
    print("All CurseForge tags found.")
    if args.check:
        return
    if not args.project:
        sys.exit("--project is required to upload.")

    for jar, name, minecraft_versions in plan:
        metadata = {"changelog": notes, "changelogType": "markdown", "displayName": name,
                    "gameVersionNames": minecraft_versions + EXTRA_TAGS, "releaseType": release_type(version)}
        body, content_type = multipart({"metadata": json.dumps(metadata)}, "file", jar)
        result = request(f"/projects/{args.project}/upload-file", token, body, content_type)
        print(f"Uploaded {jar.name} as file {result.get('id')}")


if __name__ == "__main__":
    main()
