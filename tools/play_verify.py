import json
from google.oauth2 import service_account
from google.auth.transport.requests import AuthorizedSession
PKG='com.orient.store'
c=service_account.Credentials.from_service_account_file('play-sa.json',scopes=['https://www.googleapis.com/auth/androidpublisher'])
s=AuthorizedSession(c)
B=f'https://androidpublisher.googleapis.com/androidpublisher/v3/applications/{PKG}'
e=s.post(B+'/edits',json={}); print('EDIT',e.status_code); eid=e.json()['id']
try:
    r=s.get(B+f'/edits/{eid}/details'); print('READBACK_DETAILS',r.status_code,json.dumps(r.json(),ensure_ascii=False))
    r=s.get(B+f'/edits/{eid}/tracks'); print('READBACK_TRACKS',r.status_code,json.dumps(r.json(),ensure_ascii=False)[:3000])
    r=s.get(B+f'/edits/{eid}/bundles'); print('READBACK_BUNDLES',r.status_code,json.dumps(r.json())[:1000])
    r=s.get(B+f'/edits/{eid}/listings')
    for l in r.json().get('listings',[]):
        print('READBACK_LISTING',l['language'],l.get('title'),'|',l.get('shortDescription'))
        for t in ['icon','featureGraphic','phoneScreenshots','sevenInchScreenshots','tenInchScreenshots']:
            r2=s.get(B+f"/edits/{eid}/listings/{l['language']}/{t}")
            print('READBACK_IMAGES',l['language'],t,r2.status_code,len(r2.json().get('images',[])))
finally:
    print('DELETE_EDIT',s.delete(B+f'/edits/{eid}').status_code)
