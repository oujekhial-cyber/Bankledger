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
    # Recent Android build-tools use "V2 Signer:" instead of "Signer #1".
    # Trust neither format without the preceding successful apksigner verification.
    legacy = re.findall(
        r"^Signer #(\d+) certificate SHA-256 digest:[ \t]*([0-9a-fA-F]{64})[ \t]*$",
        report, re.MULTILINE,
    )
    modern = re.findall(
        r"^V2 Signer: certificate SHA-256 digest:[ \t]*([0-9a-fA-F]{64})[ \t]*$",
        report, re.MULTILINE,
    )
    counts = re.findall(r"^Number of signers:[ \t]*(\d+)[ \t]*$", report, re.MULTILINE)
    if counts and counts != ["1"]:
        raise ValueError("Expected exactly one APK signer in the verified report.")
    if modern:
        if legacy or len(modern) != 1 or counts != ["1"]:
            raise ValueError("Expected one unambiguous V2 signer and explicit signer count of one.")
        actual = modern[0].lower()
    else:
        if len(legacy) != 1 or legacy[0][0] != "1":
            raise ValueError("Expected exactly one APK signer; missing, duplicate or multiple signers rejected.")
        actual = legacy[0][1].lower()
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
