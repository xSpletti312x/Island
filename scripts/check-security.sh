#!/usr/bin/env bash
# Fast guardrails for unintentional permission or signing-artifact regressions.
# Not a substitute for dependency, runtime, or device testing.
set -euo pipefail
cd "$(dirname "$0")/.."
python3 -E - <<'PY'
import pathlib, re, xml.etree.ElementTree as ET
root=pathlib.Path('.')
a='{http://schemas.android.com/apk/res/android}'
manifest=ET.parse(root/'app/src/main/AndroidManifest.xml').getroot()
perms={n.get(a+'name') for n in manifest.findall('uses-permission')}
allowed={'android.permission.SYSTEM_ALERT_WINDOW','android.permission.PACKAGE_USAGE_STATS',
'android.permission.RECEIVE_BOOT_COMPLETED','android.permission.READ_PHONE_STATE'}
assert perms==allowed, f'Unexpected permissions: {perms-allowed}'
app=manifest.find('application')
assert app.get(a+'allowBackup')=='false'
assert app.get(a+'usesCleartextTraffic')=='false'
assert app.get(a+'fullBackupContent')=='false'
assert app.get(a+'dataExtractionRules')=='@xml/data_extraction_rules'
assert app.get(a+'debuggable')!='true'
for tag in ('provider','receiver','service','activity'):
 for node in app.findall(tag):
  if node.get(a+'exported')=='true':
   name=node.get(a+'name')
   assert ((tag,name)==('activity','.Main') or
       (tag,name,node.get(a+'permission')) in {
        ('service','.IslandService','android.permission.BIND_NOTIFICATION_LISTENER_SERVICE'),
        ('service','.IslandTap','android.permission.BIND_ACCESSIBILITY_SERVICE')})
tap=ET.parse(root/'app/src/main/res/xml/tap.xml').getroot()
for field in ('canRetrieveWindowContent','canPerformGestures','canRequestFilterKeyEvents'):
 assert tap.get(a+field)=='false'
rules=ET.parse(root/'app/src/main/res/xml/data_extraction_rules.xml').getroot()
for mode in ('cloud-backup','device-transfer'):
 assert {'root','file','database','sharedpref','external'} <= {n.get('domain') for n in rules.find(mode).findall('exclude')}
import subprocess
try:
 tracked=subprocess.check_output(['git','ls-files','-z'],stderr=subprocess.DEVNULL).decode().split('\0')
except subprocess.CalledProcessError:
 tracked=[str(p.relative_to(root)) for p in root.rglob('*') if p.is_file()]
for name in tracked:
 p=pathlib.Path(name)
 assert p.suffix.lower() not in {'.apk','.aab','.jks','.keystore','.p12','.pem','.key','.idsig','.pfx','.pkcs12','.pkcs8','.p8'}, 'Unexpected binary or key in source tree'
 assert p.name not in {'pass','key.properties','keystore.properties','local.properties','signing.properties','secrets.properties'} and not p.name.startswith('.env')
secret = re.compile(r'(?:gh[pousr]_[A-Za-z0-9]{20,}|github_pat_[A-Za-z0-9_]{20,}|AKIA[A-Z0-9]{16}|-----BEGIN (?:RSA |EC |OPENSSH |ENCRYPTED )?PRIVATE KEY-----)')
for name in tracked:
 p=pathlib.Path(name)
 if not p.is_file() or p.suffix.lower() not in {'.kt','.kts','.xml','.md','.sh','.properties','.txt','.bat','.yml','.yaml'}:
  continue
 assert not secret.search(p.read_text(encoding='utf-8',errors='replace')), f'Potential secret in {name}'
print('Manifest, backup, accessibility, key-file and common secret-pattern guard passed.')
PY
