import pathlib, re, sys
root = pathlib.Path('.')
errors = []
manifest = (root/'app/src/main/AndroidManifest.xml').read_text()
if 'uses-permission' in manifest: errors.append('manifest declares a permission')
if 'com.orient.store' not in (root/'app/build.gradle').read_text(): errors.append('package missing')
gradle = (root/'app/build.gradle').read_text()
m = re.search(r'targetSdk (\d+)', gradle)
if not m or int(m.group(1)) < 35: errors.append('targetSdk below 35')
src = '\n'.join(p.read_text(errors='ignore') for p in (root/'app/src/main/java').rglob('*.java'))
for needle in ['Press back again to exit', 'اضغط مرة ثانية للخروج', '2000',
               '"Edit"', '"Delete"', 'تعديل', 'حذف',
               'https://roidnet.com/links/app-privacy.html']:
    if needle not in src: errors.append(f'missing in source: {needle}')
if re.search(r'[٠-٩]', src): errors.append('Arabic-Indic digit in source')
for banned in ['QUERY_ALL_PACKAGES', 'com.google.android.gms.ads', 'INTERNET']:
    if banned in manifest or banned in src: errors.append(f'banned token present: {banned}')
if errors:
    print('GUARD_FAILED'); [print(' -', e) for e in errors]; sys.exit(1)
print('GUARD_OK targetSdk=' + m.group(1) + ' permissions=0 double-back=present edit/delete=present latin-digits=ok')
