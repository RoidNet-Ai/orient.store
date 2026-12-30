import subprocess, sys, time, xml.etree.ElementTree as ET, os
def sh(*args, check=True):
    r = subprocess.run(args, capture_output=True, text=True)
    if check and r.returncode != 0:
        print('CMD_FAIL', args, r.stdout[-500:], r.stderr[-500:]); sys.exit(1)
    return r.stdout
def dump():
    sh('adb','shell','uiautomator','dump','/sdcard/w.xml')
    sh('adb','pull','/sdcard/w.xml','/tmp/w.xml')
    return ET.parse('/tmp/w.xml').getroot()
def find(text, root=None):
    root = root if root is not None else dump()
    for n in root.iter('node'):
        if text in (n.get('text') or '') or text in (n.get('content-desc') or ''):
            b = n.get('bounds'); nums = [int(x) for x in b.replace('][',',').strip('[]').split(',')]
            return (nums[0]+nums[2])//2, (nums[1]+nums[3])//2
    return None
def tap_text(text, required=True):
    for i in range(10):
        pos = find(text)
        if pos:
            sh('adb','shell','input','tap',str(pos[0]),str(pos[1])); time.sleep(1.2); return True
        time.sleep(1)
    if required: print('NOT_FOUND', text); dump_text(); sys.exit(1)
    return False
def dump_text():
    root = dump(); print('SCREEN_TEXT', [n.get('text') for n in root.iter('node') if n.get('text')][:60])
def shot(name):
    os.makedirs('emu-shots', exist_ok=True)
    with open(f'emu-shots/{name}.png','wb') as f:
        subprocess.run(['adb','exec-out','screencap','-p'], stdout=f, check=True)
    print('SHOT', name)
def key(code): sh('adb','shell','input','keyevent',str(code)); time.sleep(1)

apk = sys.argv[1]
sh('adb','install','-r',apk)
print('INSTALLED')
sh('adb','shell','am','start','-n','com.orient.store/.MainActivity'); time.sleep(3)
tap_text('Start', required=False)
dump_text(); shot('01-home-empty')
# quick add Milk, then add Eggs via form
tap_text('Milk'); dump_text(); shot('02-list-one')
tap_text('+ Add'); dump_text(); shot('03-add-form')
# tap name field (hint text) and type
tap_text('For example: Milk')
sh('adb','shell','input','text','Eggs'); time.sleep(0.8)
key(4)  # close keyboard; form back goes home? No: keyboard consumes it
time.sleep(0.8)
root = dump(); texts=[n.get('text') for n in root.iter('node') if n.get('text')]
print('AFTER_TYPE', texts[:40])
if 'Save item' not in texts:
    # keyboard back went home; reopen add - name may be lost, redo typing then tap save directly
    tap_text('+ Add'); tap_text('For example: Milk'); sh('adb','shell','input','text','Eggs'); time.sleep(0.8)
tap_text('Save item'); dump_text(); shot('04-list-two')
assert find('Eggs'), 'Eggs not in list after save'
assert find('Edit') and find('Delete'), 'Edit/Delete missing'
print('CORE_FLOW_OK add+list+edit/delete-visible')
# edit first item
tap_text('Edit'); dump_text(); shot('05-edit-form')
tap_text('Cancel')
# about
tap_text('About'); dump_text(); shot('06-about')
assert find('Privacy policy'), 'privacy button missing'
tap_text('My list')
# double back: first stays with notice, second exits
key(4); shot('07-back-notice'); dump_text()
root = dump(); texts=[n.get('text') for n in root.iter('node') if n.get('text')]
print('AFTER_FIRST_BACK', texts[:20])
key(4); time.sleep(1.5)
focus = sh('adb','shell','dumpsys','window','windows')
gone = 'com.orient.store/com.orient.store.MainActivity' not in focus.split('mCurrentFocus')[-1][:200] if 'mCurrentFocus' in focus else True
print('BACK_EXIT_OK' if gone else 'BACK_EXIT_UNCLEAR')
shot('08-after-exit')
# launcher icon proof: home, swipe up to drawer, search Orient
key(3); time.sleep(1.5)
sh('adb','shell','input','swipe','540','1800','540','600','300'); time.sleep(2)
shot('09-drawer')
tap_text('Orient Shopping', required=False)
time.sleep(1)
print('EMU_DONE')

# Arabic UI captures for store images
sh('adb','shell','am','start','-n','com.orient.store/.MainActivity'); time.sleep(2)
switched=False
for attempt in range(3):
    if find('English'): switched=True; break
    pos=find('العربية'); print('AR_BUTTON_POS',pos)
    if pos: sh('adb','shell','input','tap',str(pos[0]),str(pos[1]))
    time.sleep(1.5); dump_text()
    if find('English'): switched=True; break
print('AR_SWITCHED', switched)
if switched:
    dump_text(); shot('ar-01-list')
    tap_text('إضافة', required=False); dump_text(); shot('ar-02-add')
    tap_text('إلغاء', required=False)
    tap_text('حول التطبيق', required=False); dump_text(); shot('ar-03-about')
    tap_text('قائمتي', required=False); shot('ar-04-list')
print('AR_SHOTS_DONE')
