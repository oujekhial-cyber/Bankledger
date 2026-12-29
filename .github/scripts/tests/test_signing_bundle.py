import base64
from pathlib import Path
import shutil
import stat
import subprocess
import tempfile
import unittest
import zipfile


class OwnerBundleTest(unittest.TestCase):
    def setUp(self):
        self.temporary = tempfile.TemporaryDirectory()
        self.addCleanup(self.temporary.cleanup)
        self.root = Path(self.temporary.name)
        scripts = self.root / 'scripts'
        scripts.mkdir()
        self.script = scripts / 'create-signing-bundle.py'
        shutil.copy(Path(__file__).resolve().parents[3] / 'scripts' / self.script.name, self.script)

    def run_script(self):
        return subprocess.run(['python3', str(self.script)], capture_output=True, text=True)

    def test_bundle_is_private_and_repeat_runs_keep_exact_same_key(self):
        first = self.run_script()
        self.assertEqual(0, first.returncode, first.stderr)
        key = self.root / '.signing-private' / 'paperlauncher.p12'
        original = key.read_bytes()
        bundle = self.root / 'deliverables' / 'FasaLauncher-signing-setup.zip'
        self.assertEqual(0o600, stat.S_IMODE(bundle.stat().st_mode))
        self.assertEqual(0o600, stat.S_IMODE(key.stat().st_mode))
        with zipfile.ZipFile(bundle) as archive:
            self.assertEqual(original, base64.b64decode(archive.read('LAUNCHER_KEYSTORE_BASE64.txt'), validate=True))
            self.assertEqual((self.root / 'launcher/signing/release-certificate.sha256').read_bytes(), archive.read('PUBLIC-CERTIFICATE-SHA256.txt'))
            password = archive.read('LAUNCHER_KEYSTORE_PASSWORD.txt').decode()
            self.assertNotIn(password, first.stdout + first.stderr)
        second = self.run_script()
        self.assertEqual(0, second.returncode)
        self.assertEqual(original, key.read_bytes())

    def test_partial_material_is_never_overwritten(self):
        private = self.root / '.signing-private'
        private.mkdir()
        password = private / 'LAUNCHER_KEYSTORE_PASSWORD.txt'
        password.write_text('test-only-sentinel')
        self.assertNotEqual(0, self.run_script().returncode)
        self.assertEqual('test-only-sentinel', password.read_text())
        self.assertFalse((private / 'paperlauncher.p12').exists())

    def test_pinned_identity_blocks_regeneration_after_lost_key(self):
        pin = self.root / 'launcher/signing/release-certificate.sha256'
        pin.parent.mkdir(parents=True)
        pin.write_text('a1' * 32 + '\n')
        self.assertNotEqual(0, self.run_script().returncode)
        self.assertFalse((self.root / '.signing-private/paperlauncher.p12').exists())
        self.assertEqual('a1' * 32 + '\n', pin.read_text())


if __name__ == '__main__':
    unittest.main()
