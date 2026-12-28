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
os.chmod(private, 0o700)
bundle = root / 'deliverables' / 'FasaLauncher-signing-setup.zip'
legacy_bundle = root / 'deliverables' / 'PaperLauncher-signing-setup.zip'
if bundle.exists() or legacy_bundle.exists():
    print('Existing signing setup bundle retained; no key rotation performed.')
    raise SystemExit(0)
pin = root / 'launcher' / 'signing' / 'release-certificate.sha256'
if pin.exists():
    raise SystemExit('A release key is already pinned. Restore the owner backup; refusing to generate a replacement key.')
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
                    '-subj', '/CN=FasaLauncher Release/', '-keyout', str(key), '-out', str(certificate)],
                   check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    subprocess.run(['openssl', 'pkcs12', '-export', '-inkey', str(key), '-in', str(certificate),
                    '-name', 'paperlauncher', '-out', str(keystore), '-passout', 'file:' + str(password_file)],
                   check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
os.chmod(keystore, 0o600)
encoded = private / 'LAUNCHER_KEYSTORE_BASE64.txt'
encoded.write_text(base64.b64encode(keystore.read_bytes()).decode('ascii'), encoding='ascii')
os.chmod(encoded, 0o600)
# Pin only the PUBLIC certificate fingerprint; no key or password belongs in Git.
result = subprocess.run(['openssl', 'pkcs12', '-in', str(keystore), '-passin', 'file:' + str(password_file), '-clcerts', '-nokeys'], check=True, capture_output=True)
certificate = subprocess.run(['openssl', 'x509', '-noout', '-fingerprint', '-sha256'], input=result.stdout, check=True, capture_output=True).stdout.decode('ascii')
fingerprint = certificate.strip().split('=',1)[1].replace(':','').lower()
assert len(fingerprint)==64 and all(c in '0123456789abcdef' for c in fingerprint)
pin = root / 'launcher' / 'signing' / 'release-certificate.sha256'
if pin.exists() and pin.read_text().strip()!=fingerprint:
    raise SystemExit('A different public signing pin already exists; refusing silent key rotation.')
pin.parent.mkdir(parents=True, exist_ok=True)
pin.write_text(fingerprint+'\n',encoding='ascii')
readme = '''FasaLauncher — PRIVATE signing setup / بستهٔ خصوصی امضا

این بسته حاوی کلید خصوصی انتشار و رمز آن است. آن را در چت، Issue، مخزن یا گروه عمومی ارسال نکنید.
یک نسخهٔ پشتیبان آفلاین امن نگه دارید. از این پس همین کلید باید ثابت بماند.
کلید تازه نمی‌تواند نصب قدیمیِ امضاشده با کلید گم‌شده را ارتقا دهد.
قبل از هر حذف احتمالی، تنظیمات و چیدمان را خروجی بگیرید؛ ویجت‌ها بعد از حذف نیاز به اتصال مجدد دارند.

ثبت امن توسط مالک مخزن در GitHub:
Repository Settings -> Secrets and variables -> Actions -> New repository secret
1. Name: LAUNCHER_KEYSTORE_BASE64
   Value: تمام محتوای فایل LAUNCHER_KEYSTORE_BASE64.txt داخل همین ZIP
2. Name: LAUNCHER_KEYSTORE_PASSWORD
   Value: تمام محتوای فایل LAUNCHER_KEYSTORE_PASSWORD.txt داخل همین ZIP
نام‌ها باید دقیقاً همین باشند؛ رمز و محتوای فایل‌ها را برای دستیار نفرستید.
Alias داخلی: paperlauncher (نام فنی است و عمداً ثابت می‌ماند).
اثر انگشت عمومیِ مورد انتظار در فایل PUBLIC-CERTIFICATE-SHA256.txt آمده است؛ این فایل کلید نیست.

پس از ثبت هر دو Secret:
Actions -> Build FasaLauncher APK -> Run workflow
Branch: arena/e9f0cb2e-bankledger
یک اجرای تازه شروع کنید؛ Re-run یک اجرای قدیمی شماره نسخهٔ تازه ایجاد نمی‌کند.
فقط FasaLauncher-updateable-apk را برای نصب دریافت کنید؛ خروجی debug برای توسعه است.
اگر Secret ناقص/کلید متفاوت باشد، انتشار باید متوقف شود و هیچ APK موقت جایگزین نشود.

برای ورود از 0.9 debug به زنجیرهٔ امضای تازه ممکن است یک بار مهاجرت لازم شود.
ابتدا APK امضاشده آماده و پشتیبان گرفته شود؛ تا آن زمان نسخهٔ نصب‌شده را حذف نکنید.
بعد از نصب اولین release هم‌کلید، ساخت بعدی با همان کلید و versionCode بالاتر باید با Update نصب شود.
تأیید حفظ چیدمان و ویجت روی گوشی واقعی، پیش از شروع مرحلهٔ بعد لازم است.

The current Arena GitHub integration returned HTTP 403 for Actions-secret administration.
The owner must set these secrets in GitHub. Never share GitHub tokens, the private key or its password in chat.
'''
bundle.parent.mkdir(exist_ok=True)
with zipfile.ZipFile(bundle, 'w', zipfile.ZIP_DEFLATED) as archive:
    archive.write(keystore, keystore.name)
    archive.write(encoded, encoded.name)
    archive.write(password_file, password_file.name)
    archive.writestr('READ-ME-FIRST-FA.txt', readme)
    archive.writestr('PUBLIC-CERTIFICATE-SHA256.txt',fingerprint+'\n')
os.chmod(bundle, 0o600)
print('Private signing setup bundle created. No signing material was added to Git.')
