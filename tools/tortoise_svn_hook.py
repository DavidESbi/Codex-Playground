#!/usr/bin/env python3
"""Client-side TortoiseSVN hook to enforce patch versions and log commits."""
from __future__ import annotations

import json
import re
import sys
import urllib.request

PATCH_PATTERN = re.compile(r"Patch:\s*(\d+\.\d+\.\d+)", re.IGNORECASE)
DEFAULT_TIMEOUT = 5


def read_message(path: str) -> str:
    with open(path, "r", encoding="utf-8") as handle:
        return handle.read()


def send_to_backend(url: str, payload: dict[str, str]) -> None:
    data = json.dumps(payload).encode("utf-8")
    request = urllib.request.Request(
        url,
        data=data,
        headers={"Content-Type": "application/json"},
    )
    with urllib.request.urlopen(request, timeout=DEFAULT_TIMEOUT) as response:
        if response.status >= 400:
            raise RuntimeError(f"Backend error: {response.status}")

def backend_available(backend_url: str) -> None:
    url = f"{backend_url.rstrip('/')}/api/health"
    request = urllib.request.Request(url)
    with urllib.request.urlopen(request, timeout=DEFAULT_TIMEOUT) as response:
        if response.status >= 400:
            raise RuntimeError(f"Backend error: {response.status}")


def extract_patch_name(message: str) -> str:
    match = PATCH_PATTERN.search(message)
    if not match:
        raise ValueError("Commit message must include a patch line like: Patch: 1.2.3")
    return match.group(1)


def run_check(message_file: str, backend_url: str) -> int:
    message = read_message(message_file)
    extract_patch_name(message)
    backend_available(backend_url)
    return 0


def run_commit(message_file: str, author: str, commit_number: str, backend_url: str) -> int:
    message = read_message(message_file)
    patch_name = extract_patch_name(message)
    backend_available(backend_url)
    description = message.strip()

    send_to_backend(
        f"{backend_url.rstrip('/')}/api/commits",
        {
            "commitNumber": commit_number,
            "author": author,
            "description": description,
            "patchName": patch_name,
        },
    )

    print(f"Commit logged under patch {patch_name}.")
    return 0


def main() -> int:
    if len(sys.argv) < 2:
        print(
            "Usage: tortoise_svn_hook.py [--check|--commit] <message-file> <author> "
            "<commit-number> <backend-url>"
        )
        return 1

    args = sys.argv[1:]
    mode = "commit"
    if args[0].startswith("--"):
        mode = args[0].lstrip("-")
        args = args[1:]

    try:
        if mode == "check":
            if len(args) < 2:
                print("Usage: tortoise_svn_hook.py --check <message-file> <backend-url>")
                return 1
            return run_check(args[0], args[1])

        if len(args) < 4:
            print("Usage: tortoise_svn_hook.py --commit <message-file> <author> <commit-number> <backend-url>")
            return 1
        return run_commit(args[0], args[1], args[2], args[3])
    except ValueError as error:
        print(error)
        return 1


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except Exception as error:
        print(f"Commit blocked because the backend is unavailable: {error}")
        raise SystemExit(1)
