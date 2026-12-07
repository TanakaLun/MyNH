#!/usr/bin/env python3
"""Resolve Android versions; optionally prepare a manual release in version.properties."""

import argparse
import json
import os
from pathlib import Path
import re
import sys


SEMVER = re.compile(r"(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)\.(0|[1-9][0-9]*)", re.ASCII)
MAX_CODE = 2_100_000_000


def resolve(args):
    values = {}
    for line in args.file.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if not line or line.startswith("#"):
            continue
        key, separator, value = line.partition("=")
        key, value = key.strip(), value.strip()
        if not separator or key not in {"versionName", "versionCodeBase"} or key in values:
            raise ValueError("version.properties must contain versionName and versionCodeBase exactly once")
        values[key] = value
    if set(values) != {"versionName", "versionCodeBase"}:
        raise ValueError("version.properties requires versionName and versionCodeBase")
    name = values["versionName"]
    if not SEMVER.fullmatch(name):
        raise ValueError(f"invalid semantic version: {name!r}; expected X.Y.Z without leading zeros")
    base = values["versionCodeBase"]
    if not re.fullmatch(r"[1-9][0-9]*", base, re.ASCII):
        raise ValueError("versionCodeBase must be a positive integer")
    if not re.fullmatch(r"[1-9][0-9]*", args.run_number, re.ASCII):
        raise ValueError("run number must be a positive integer")
    code = int(base) + int(args.run_number)
    if not 0 < int(base) <= MAX_CODE or code > MAX_CODE:
        raise ValueError(f"Android versionCode must be between 1 and {MAX_CODE}")

    release = args.event == "workflow_dispatch" and args.bump != "none"
    tag = ""
    if release:
        if not args.default_branch or args.ref != f"refs/heads/{args.default_branch}":
            raise ValueError("manual releases must run on the repository default branch")
        parts = [int(part) for part in name.split(".")]
        index = {"major": 0, "minor": 1, "patch": 2}[args.bump]
        parts[index] += 1
        parts[index + 1:] = [0] * (2 - index)
        name = ".".join(map(str, parts))
        tag = f"v{name}"
    elif args.ref.startswith("refs/tags/"):
        tag = args.ref.removeprefix("refs/tags/")
        if not tag.startswith("v") or not SEMVER.fullmatch(tag[1:]):
            raise ValueError("release tags must have the form vX.Y.Z")
        if tag != f"v{name}":
            raise ValueError(f"release tag {tag!r} does not match source version v{name}")
    else:
        name = f"{name}-dev.{code}"

    if release and args.write:
        args.file.write_text(f"versionName={name}\nversionCodeBase={base}\n", encoding="utf-8")
    return {"name": name, "code": code, "release": str(release).lower(), "tag": tag}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--file", type=Path, default=Path("version.properties"))
    parser.add_argument("--event", choices=("push", "workflow_dispatch"), default="push")
    parser.add_argument("--ref", default="refs/heads/miuix")
    parser.add_argument("--default-branch", default="")
    parser.add_argument("--bump", choices=("none", "patch", "minor", "major"), default="none")
    parser.add_argument("--run-number", required=True)
    parser.add_argument("--write", action="store_true", help="persist a prepared manual release")
    parser.add_argument("--github", action="store_true", help="also export GitHub step outputs and Gradle environment")
    args = parser.parse_args()
    try:
        result = resolve(args)
        if args.github:
            with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as output:
                for key, value in result.items():
                    output.write(f"{key}={value}\n")
            with open(os.environ["GITHUB_ENV"], "a", encoding="utf-8") as environment:
                environment.write(f"ORG_GRADLE_PROJECT_versionName={result['name']}\n")
                environment.write(f"ORG_GRADLE_PROJECT_versionCode={result['code']}\n")
        print(json.dumps(result))
    except (ValueError, OSError, KeyError) as error:
        parser.exit(2, f"version: {error}\n")


if __name__ == "__main__":
    main()
