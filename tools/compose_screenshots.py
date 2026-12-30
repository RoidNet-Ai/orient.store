from PIL import Image, ImageDraw, ImageFont
import os
W,H=1080,1920
TEAL_D=(5,74,66); TEAL=(16,150,128)
FB='/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
FA='/usr/share/fonts/truetype/noto/NotoSansArabic-Bold.ttf'
# fallback fonts on CI runner
for p in [FB,'/usr/share/fonts/truetype/liberation/LiberationSans-Bold.ttf']:
    if os.path.exists(p): FB=p; break
def gradient():
    img=Image.new('RGB',(W,H)); d=ImageDraw.Draw(img)
    for y in range(H):
        t=y/H; d.line([(0,y),(W,y)],fill=tuple(int(TEAL_D[i]+(TEAL[i]-TEAL_D[i])*t) for i in range(3)))
    return img
SETS={
 'en-US': (['01-home-empty','02-list-one','03-add-form','04-list-two','05-edit-form','06-about','04-list-two','01-home-empty'],
           ['Your shopping list','Tap to add fast','One step at a time','Tick as you buy','Edit any item','Private and offline','Clear and simple','Start in seconds'], FB, {}),
 'ar': (['ar-01-list','ar-02-add','ar-04-list','ar-01-list','ar-02-add','ar-03-about','ar-04-list','ar-01-list'],
        ['قائمة التسوق','أضف بسرعة','خطوة بخطوة','علّم أثناء الشراء','عدّل أي غرض','خصوصية ودون إنترنت','واضحة وبسيطة','ابدأ في ثوانٍ'], FA, {'direction':'rtl','language':'ar'}),
 'de-DE': (['01-home-empty','02-list-one','03-add-form','04-list-two','05-edit-form','06-about','04-list-two','01-home-empty'],
           ['Ihre Einkaufsliste','Schnell hinzufügen','Schritt für Schritt','Beim Kauf abhaken','Artikel bearbeiten','Privat und offline','Klar und einfach','In Sekunden starten'], FB, {}),
}
os.makedirs('store/images',exist_ok=True)
for lang,(shots,heads,font_path,kw) in SETS.items():
    for i,(shot,head) in enumerate(zip(shots,heads),1):
        img=gradient(); d=ImageDraw.Draw(img)
        font=ImageFont.truetype(font_path,72)
        # wrap headline to 2 lines max by words
        words=head.split(); lines=[]; cur=''
        for w in words:
            trial=(cur+' '+w).strip()
            if d.textlength(trial,font=font,**kw)>920 and cur: lines.append(cur); cur=w
            else: cur=trial
        lines.append(cur)
        y=70
        for line in lines[:2]:
            tw=d.textlength(line,font=font,**kw)
            d.text(((W-tw)/2,y),line,font=font,fill='white',**kw); y+=92
        src=f'emu-shots/{shot}.png'
        if not os.path.exists(src): src='emu-shots/04-list-two.png'
        phone=Image.open(src).convert('RGB')
        pw=760; ph=int(phone.height*pw/phone.width); ph=min(ph,1480)
        phone=phone.resize((pw,ph))
        x=(W-pw)//2; yy=300
        d.rounded_rectangle([x-10,yy-10,x+pw+10,yy+ph+10],radius=44,fill=(255,255,255))
        img.paste(phone,(x,yy))
        out=f'store/images/phone-{lang}-{i:02d}.png'
        img.save(out); print('COMPOSED',out,img.size)
