import json, sys, os
from google.oauth2 import service_account
from google.auth.transport.requests import AuthorizedSession

PKG = 'com.orient.store'
VERSION_CODE = 3
LANGS = ['en-US', 'ar', 'de-DE']

c = service_account.Credentials.from_service_account_file(
    'play-sa.json', scopes=['https://www.googleapis.com/auth/androidpublisher'])
s = AuthorizedSession(c)
B = f'https://androidpublisher.googleapis.com/androidpublisher/v3/applications/{PKG}'
UP = f'https://androidpublisher.googleapis.com/upload/androidpublisher/v3/applications/{PKG}'

def check(name, r, ok=(200, 201, 204)):
    print(name, r.status_code, r.text[:800] if r.status_code not in ok else '')
    if r.status_code not in ok:
        raise SystemExit(f'FAILED {name} {r.status_code}')
    return r

# 1) Data Safety: no data collected (write-only endpoint, 204 is the evidence)
csv_text = open('store/data_safety.csv').read()
r = s.post(B + '/dataSafety', json={'safetyLabels': csv_text})
print('DATA_SAFETY_POST', r.status_code, r.text[:800])
if r.status_code not in (200, 204):
    raise SystemExit('DATA_SAFETY_FAILED')

# 2) Edit: details, listings, images, bundle, production release, explicit send
e = check('EDIT_CREATE', s.post(B + '/edits', json={}))
eid = e.json()['id']
print('EDIT_ID', eid)
try:
    check('DETAILS', s.put(B + f'/edits/{eid}/details', json={
        'defaultLanguage': 'en-US',
        'contactEmail': 'info@roidnet.com',
        'contactWebsite': 'https://roidnet.com',
        'contactPhone': '+905510185488',
    }))
    listings = {}
    for lang in LANGS:
        data = json.load(open(f'store/listings/{lang}.json'))
        listings[lang] = data
        check(f'LISTING_{lang}', s.put(B + f'/edits/{eid}/listings/{lang}', json={
            'language': lang,
            'title': data['title'],
            'shortDescription': data['shortDescription'],
            'fullDescription': data['fullDescription'],
        }))
    for lang in LANGS:
        for img_type in ['icon', 'featureGraphic', 'phoneScreenshots',
                         'sevenInchScreenshots', 'tenInchScreenshots']:
            r = s.delete(B + f'/edits/{eid}/listings/{lang}/{img_type}')
            print(f'IMG_DELETE {lang} {img_type}', r.status_code)
        uploads = [('icon', 'store/images/icon-512.png'),
                   ('featureGraphic', f'store/images/feature-{lang}.png')]
        uploads += [('phoneScreenshots', f'store/images/phone-{lang}-{i:02d}.png') for i in range(1, 9)]
        for img_type, path in uploads:
            with open(path, 'rb') as f:
                r = s.post(UP + f'/edits/{eid}/listings/{lang}/{img_type}',
                           params={'uploadType': 'media'},
                           data=f.read(), headers={'Content-Type': 'image/png'})
            check(f'IMG_UPLOAD {lang} {img_type} {path}', r)
        print(f'IMAGES_DONE {lang} icon=1 feature=1 phone=8')

    aab = 'app/build/outputs/bundle/release/app-release.aab'
    with open(aab, 'rb') as f:
        r = s.post(UP + f'/edits/{eid}/bundles', params={'uploadType': 'media'},
                   data=f.read(), headers={'Content-Type': 'application/octet-stream'})
    check('BUNDLE_UPLOAD', r)
    print('BUNDLE', r.json())

    notes = [{'language': lang, 'text': listings[lang]['releaseNotes']} for lang in LANGS]
    check('TRACK_PRODUCTION', s.put(B + f'/edits/{eid}/tracks/production', json={
        'track': 'production',
        'releases': [{
            'name': '2.0.0',
            'versionCodes': [str(VERSION_CODE)],
            'status': 'completed',
            'releaseNotes': notes,
        }],
    }))
    if os.environ.get('SAVE_ONLY') == '1':
        r2 = s.post(B + f'/edits/{eid}:commit', params={'changesNotSentForReview': 'true'})
        print('SAVE_ONLY_COMMIT_TRUE', r2.status_code, r2.text[:1000])
        if r2.status_code != 200:
            raise SystemExit('SAVE_ONLY_FAILED')
        print('SAVED_NOT_SENT save_only=true')
        raise SystemExit(0)
    r = s.post(B + f'/edits/{eid}:validate')
    print('VALIDATE', r.status_code, r.text[:1500])
    sent = False
    if r.status_code == 200:
        r = s.post(B + f'/edits/{eid}:commit', params={'changesNotSentForReview': 'false'})
        print('SEND_COMMIT', r.status_code, r.text[:1500])
        sent = r.status_code == 200
    if sent:
        print('SEND_OK changesNotSentForReview=false')
    else:
        # Save changes first, then send in a second explicit edit.
        r2 = s.post(B + f'/edits/{eid}:commit', params={'changesNotSentForReview': 'true'})
        print('SAVE_COMMIT_TRUE', r2.status_code, r2.text[:1000])
        if r2.status_code != 200:
            raise SystemExit('SAVE_FAILED')
        e2 = check('EDIT2_CREATE', s.post(B + '/edits', json={}))
        eid2 = e2.json()['id']
        r3 = s.post(B + f'/edits/{eid2}:commit', params={'changesNotSentForReview': 'false'})
        print('SEND_COMMIT_SECOND_EDIT', r3.status_code, r3.text[:1500])
        if r3.status_code != 200:
            s.delete(B + f'/edits/{eid2}')
            raise SystemExit('SEND_FAILED_SECOND_EDIT')
        print('SEND_OK_SECOND_EDIT changesNotSentForReview=false')
except SystemExit as ex:
    if ex.code == 0:
        raise
    s.delete(B + f'/edits/{eid}')
    print('EDIT_DELETED_AFTER_FAILURE')
    raise
