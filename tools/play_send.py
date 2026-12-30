import json
from google.oauth2 import service_account
from google.auth.transport.requests import AuthorizedSession
PKG='com.orient.store'
c=service_account.Credentials.from_service_account_file('play-sa.json',scopes=['https://www.googleapis.com/auth/androidpublisher'])
s=AuthorizedSession(c)
B=f'https://androidpublisher.googleapis.com/androidpublisher/v3/applications/{PKG}'
e=s.post(B+'/edits',json={}); print('EDIT_CREATE',e.status_code,e.text[:300])
eid=e.json()['id']
r=s.post(B+f'/edits/{eid}:validate'); print('VALIDATE',r.status_code,r.text[:1000])
r=s.post(B+f'/edits/{eid}:commit'); print('COMMIT_OMIT_PARAM',r.status_code,r.text[:1000])
if r.status_code==200:
    print('SEND_OK_OMIT_PARAM')
else:
    print('DELETE_EDIT',s.delete(B+f'/edits/{eid}').status_code)
    raise SystemExit('SEND_OMIT_FAILED')
