#!/usr/bin/env python3
"""Fail on an incomplete store, an unexpected executable, or an API/package regression."""
import hashlib, os, struct, subprocess, sys, xml.etree.ElementTree as ET
from pathlib import Path
from zipfile import ZipFile
apk=Path(sys.argv[1])
root=Path(__file__).resolve().parent.parent
bin=Path(os.environ['BUILD_TOOLS'])
def run(*args):
    return subprocess.run(args,capture_output=True,text=True,check=True).stdout
def sdk_tool(name):
    if os.name == 'nt':
        if name == 'apksigner':
            return ('java','-jar',bin/'lib/apksigner.jar')
        return (bin/(name+'.exe'),)
    return (bin/name,)
def check(ok,description):
    if not ok:raise SystemExit("FAIL "+description)
    print("PASS "+description)
r=ET.parse(root/'app/src/main/AndroidManifest.xml').getroot()
ns='{http://schemas.android.com/apk/res/android}'
package=r.get('package')
version=r.get(ns+'versionName');code=r.get(ns+'versionCode')
sig=run(*sdk_tool('apksigner'),'verify','--verbose','--print-certs',apk)
check('Verified using v2 scheme (APK Signature Scheme v2): true' in sig and
      'Verified using v3 scheme (APK Signature Scheme v3): true' in sig,'APK v2 and v3 signatures')
cert=os.environ.get("EXPECTED_CERT","dbc403ae0dad5287cbda1c0ae84a69742106d5035a25af4fabaa5df88f2c0f8e")
check('Number of signers: 1' in sig and f'Signer #1 certificate SHA-256 digest: {cert}\n' in sig, 'Expected signer '+cert)
run(*sdk_tool('zipalign'),'-c','4',apk)
print('PASS APK alignment')
badging=run(*sdk_tool('aapt'),'dump','badging',apk)
check(f"package: name='{package}' versionCode='{code}' versionName='{version}'" in badging and package=='com.synbios.companion.mobile' and int(code)==36 and version=='2.4.5','Package and version '+package+' '+version+' ('+code+')')
check("sdkVersion:'26'" in badging and "targetSdkVersion:'35'" in badging,"API 26 through target 35")
check("launchable-activity: name='com.synbios.companion.MainActivity'" in badging and "application-debuggable" not in badging,'Launchable release activity')
perms=[l for l in badging.splitlines() if l.startswith('uses-permission:')]
check(set(perms)=={"uses-permission: name='android.permission.INTERNET'", "uses-permission: name='android.permission.SYSTEM_ALERT_WINDOW'"} and len(perms)==2,'Only INTERNET and optional owner-granted overlay requested')
with ZipFile(apk) as z:
    names=z.namelist()
    check(z.testzip() is None and len(names)==len(set(names)) and 'classes.dex' in names,'Intact ZIP, distinct members and compiled DEX')
    check([n for n in names if n.endswith(('.gguf','.jks','.p12','.keystore','.jar','.py')) or n.startswith('assets/')]==['assets/starter.gguf'],'Only the pinned model asset and no signing files or host tests')
    check(hashlib.sha256(z.read('assets/starter.gguf')).hexdigest()=='2e8040ceae7815abe0dcb3540b9995eaa1fa0d2ca9e797d0a635ae4433c68c2d', 'Bundled SmolLM2 model digest')
    check(hashlib.sha256(z.read('res/raw/vectors.bin')).hexdigest()=='5357c8fd0718d21bb80f7f21122a8f7499b36f7d86e5952e27c9ea38ded815f2','GloVe 50k vocabulary digest')
    check(b'Apache License' in z.read('res/raw/notices.txt'),'Model license and data notices')
    for abi,machine in [('arm64-v8a',183),('x86_64',62)]:
        for name in ('cortex','llama'):
            path='lib/'+abi+'/libsynbios_'+name+'.so'
            data=z.read(path)
            check(data==(root/'native'/path).read_bytes(),path+' identical to source payload')
            offset=struct.unpack_from('<Q',data,32)[0]
            size,num=struct.unpack_from('<HH',data,54)
            loads=[struct.unpack_from('<IIQQQQQQ',data,offset+size*i) for i in range(num)]
            loads=[r for r in loads if r[0]==1]
            check(data[:6]==b'\x7fELF\x02\x01' and struct.unpack_from('<H',data,18)[0]==machine and
                   loads and all(r[7]>=16384 and (r[2]-r[3])%16384==0 for r in loads),abi+' '+name+' ELF LOAD alignment at least 16 KiB')
print('APK SHA-256',hashlib.sha256(apk.read_bytes()).hexdigest())
