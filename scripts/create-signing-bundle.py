"""Create an owner-only release-signing setup bundle. Never prints or commits secrets."""
from pathlib import Path
import base64
import os
import secrets
import subprocess
import tempfile
import zipfile

root = Path(__file__).resolve().parents[1]
private = root / '.signing-private'
private.mkdir(mode=0o700, exist_ok=True)
bundle = root / 'deliverables' / 'PaperLauncher-signing-setup.zip'
if bundle.exists():
    print('Existing signing setup bundle retained; no key rotation performed.')
    raise SystemExit(0)
password_file = private / 'LAUNCHER_KEYSTORE_PASSWORD.txt'
keystore = private / 'paperlauncher.p12'
if keystore.exists() or password_file.exists():
    raise SystemExit('Partial signing material exists; refusing to overwrite or rotate it.')
password_file.write_text(secrets.token_urlsafe(36), encoding='utf-8')
os.chmod(password_file, 0o600)
with tempfile.TemporaryDirectory(dir=private) as temporary:
    key = Path(temporary) / 'key.pem'
    certificate = Path(temporary) / 'certificate.pem'
    subprocess.run(['openssl', 'req', '-x509', '-newkey', 'rsa:3072', '-nodes', '-days', '10000',
                    '-subj', '/CN=Paper Launcher Release/', '-keyout', str(key), '-out', str(certificate)],
                   check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    subprocess.run(['openssl', 'pkcs12', '-export', '-inkey', str(key), '-in', str(certificate),
                    '-name', 'paperlauncher', '-out', str(keystore), '-passout', 'file:' + str(password_file)],
                   check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
os.chmod(keystore, 0o600)
encoded = private / 'LAUNCHER_KEYSTORE_BASE64.txt'
encoded.write_text(base64.b64encode(keystore.read_bytes()).decode('ascii'), encoding='ascii')
os.chmod(encoded, 0o600)
readme = '''Paper Launcher — private signing setup

This bundle contains a PRIVATE release signing key and its password. Keep an offline backup.
Do not commit it, upload it publicly, or paste any contents into chat.

In this repository on GitHub:
Settings -> Secrets and variables -> Actions -> New repository secret
1. Name LAUNCHER_KEYSTORE_BASE64: paste the CONTENT of LAUNCHER_KEYSTORE_BASE64.txt
2. Name LAUNCHER_KEYSTORE_PASSWORD: paste the CONTENT of LAUNCHER_KEYSTORE_PASSWORD.txt
Alias is fixed to paperlauncher. Do not regenerate this key for later updates.
Then run Build Paper Launcher APK on the current Arena branch.
Download PaperLauncher-updateable-apk, NOT the debug test APK.

A new key cannot update APKs signed by a lost previous debug key. Back up launcher settings
before a one-time migration, if necessary. Widgets must be added again after uninstalling.
After installing the first stable-key release, future higher-version releases with this SAME
key update in place through Android's installer. The user always approves installation.

The current Arena GitHub integration cannot write Actions secrets (HTTP 403). Configure
these two secrets in GitHub yourself; never send GitHub credentials or this signing key in chat.
'''
bundle.parent.mkdir(exist_ok=True)
with zipfile.ZipFile(bundle, 'w', zipfile.ZIP_DEFLATED) as archive:
    archive.write(keystore, keystore.name)
    archive.write(encoded, encoded.name)
    archive.write(password_file, password_file.name)
    archive.writestr('READ-ME-FIRST.txt', readme)
os.chmod(bundle, 0o600)
print('Private signing setup bundle created. No signing material was added to Git.')
