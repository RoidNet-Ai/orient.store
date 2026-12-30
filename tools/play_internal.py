from google.oauth2 import service_account
from google.auth.transport.requests import AuthorizedSession
PKG='com.orient.store'
c=service_account.Credentials.from_service_account_file('play-sa.json',scopes=['https://www.googleapis.com/auth/androidpublisher'])
s=AuthorizedSession(c)
B=f'https://androidpublisher.googleapis.com/androidpublisher/v3/applications/{PKG}'
UP=f'https://androidpublisher.googleapis.com/upload/androidpublisher/v3/applications/{PKG}'
e=s.post(B+'/edits',json={}); print('EDIT',e.status_code); eid=e.json()['id']
with open('app/build/outputs/bundle/release/app-release.aab','rb') as f:
    r=s.post(UP+f'/edits/{eid}/bundles',params={'uploadType':'media'},data=f.read(),headers={'Content-Type':'application/octet-stream'})
print('BUNDLE_UPLOAD',r.status_code,r.text[:300])
r=s.put(B+f'/edits/{eid}/tracks/internal',json={'track':'internal','releases':[{'name':'2.0.0','versionCodes':['3'],'status':'completed'}]})
print('TRACK_INTERNAL',r.status_code,r.text[:500])
r=s.post(B+f'/edits/{eid}:validate'); print('VALIDATE',r.status_code,r.text[:800])
r=s.post(B+f'/edits/{eid}:commit',params={'changesNotSentForReview':'true'})
print('COMMIT_TRUE',r.status_code,r.text[:800])
if r.status_code!=200:
    print('DELETE_EDIT',s.delete(B+f'/edits/{eid}').status_code)
