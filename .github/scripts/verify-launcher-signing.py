#!/usr/bin/env python3
"""Check verified apksigner output against the owner's public release certificate pin.

Call only AFTER `apksigner verify --verbose --print-certs` has succeeded.
This is an identity check, not a replacement for APK signature verification.
"""
from pathlib import Path
import re
import sys


def check_signer(expected: str, report: str) -> str:
    expected = expected.strip().lower()
    if not re.fullmatch(r"[0-9a-f]{64}", expected):
        raise ValueError("The public release-certificate pin must be one SHA-256 fingerprint.")
    matches = re.findall(
        r"^Signer #(\d+) certificate SHA-256 digest:\s*([0-9a-fA-F]{64})\s*$",
        report, re.MULTILINE,
    )
    if len(matches) != 1 or matches[0][0] != "1":
        raise ValueError("Expected exactly one APK signer; missing, duplicate or multiple signers rejected.")
    actual = matches[0][1].lower()
    if actual != expected:
        raise ValueError("The APK signer differs from the pinned owner key. Release stopped; do not rotate keys.")
    return actual


def main() -> int:
    if len(sys.argv) != 3:
        print("Usage: verify-launcher-signing.py PUBLIC_PIN_FILE VERIFIED_APKSIGNER_REPORT", file=sys.stderr)
        return 2
    try:
        fingerprint = check_signer(Path(sys.argv[1]).read_text(), Path(sys.argv[2]).read_text())
    except (ValueError, OSError) as error:
        print(f"Stable signing validation failed: {error}", file=sys.stderr)
        return 1
    print(f"Verified APK signer matches the public release pin: {fingerprint}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
