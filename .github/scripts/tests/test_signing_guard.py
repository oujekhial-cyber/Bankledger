import importlib.util
from pathlib import Path
import unittest

path = Path(__file__).resolve().parents[1] / 'verify-launcher-signing.py'
spec = importlib.util.spec_from_file_location('signing_guard', path)
guard = importlib.util.module_from_spec(spec)
spec.loader.exec_module(guard)


class SigningGuardTest(unittest.TestCase):
    pin = 'a1' * 32

    def report(self, fingerprint=None, signer=1):
        return f'Signer #{signer} certificate SHA-256 digest: {fingerprint or self.pin}\n'

    def test_matching_identity(self):
        self.assertEqual(self.pin, guard.check_signer(self.pin + '\n', self.report()))

    def test_hex_case(self):
        self.assertEqual(self.pin, guard.check_signer(self.pin.upper(), self.report(self.pin.upper())))

    def test_changed_key_is_rejected(self):
        with self.assertRaises(ValueError):
            guard.check_signer(self.pin, self.report('b2' * 32))

    def test_missing_or_unrelated_report(self):
        for report in ['', 'Verifies\n', 'Source Stamp Signer certificate SHA-256 digest: ' + self.pin]:
            with self.subTest(report=report), self.assertRaises(ValueError):
                guard.check_signer(self.pin, report)

    def test_extra_signer_or_duplicate_is_rejected(self):
        for report in [self.report() * 2, self.report() + self.report(signer=2), self.report(signer=2)]:
            with self.subTest(report=report), self.assertRaises(ValueError):
                guard.check_signer(self.pin, report)

    def test_invalid_pin(self):
        for pin in ['', 'not-a-fingerprint', self.pin[:-1], self.pin + 'f']:
            with self.subTest(pin=pin), self.assertRaises(ValueError):
                guard.check_signer(pin, self.report())


if __name__ == '__main__':
    unittest.main()
