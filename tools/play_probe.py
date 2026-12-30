import json,sys
from google.oauth2 import service_account
from google.auth.transport.requests import AuthorizedSession
pkg='com.orient.store'
c=service_account.Credentials.from_service_account_file('play-sa.json',scopes=['https://www.googleapis.com/auth/androidpublisher'])
s=AuthorizedSession(c)
B=f'https://androidpublisher.googleapis.com/androidpublisher/v3/applications/{pkg}'
e=s.post(B+'/edits',json={}); print('EDIT',e.status_code,e.text[:500])
eid=e.json()['id']
try:
    for name,path in [('DETAILS',f'/edits/{eid}/details'),('TRACKS',f'/edits/{eid}/tracks'),('BUNDLES',f'/edits/{eid}/bundles'),('APKS',f'/edits/{eid}/apks'),('LISTINGS',f'/edits/{eid}/listings')]:
        r=s.get(B+path); print(name,r.status_code,json.dumps(r.json(),ensure_ascii=False)[:6000])
    r=s.get(B+f'/edits/{eid}/listings'); 
    for l in r.json().get('listings',[]):
        lang=l['language']
        for t in ['icon','featureGraphic','phoneScreenshots','sevenInchScreenshots','tenInchScreenshots']:
            r2=s.get(B+f'/edits/{eid}/listings/{lang}/{t}'); print('IMAGES',lang,t,r2.status_code,len(r2.json().get('images',[])))
finally:
    d=s.delete(B+f'/edits/{eid}'); print('DELETE_EDIT',d.status_code)
