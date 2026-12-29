import json,re,wave,numpy as np
from wordfreq import top_n_list
# ---- words
bad=re.compile(r"fuck|shit|cunt|nigg|faggot|bitch|whore|slut|rape|porn|\bcock|dick\b|pussy|asshole|bastard|retard|wank|tits|penis|vagina|\bcum\b|dildo|\bfag|\bsex|blowjob|chink\b|\bspic\b|kike|paki\b|tranny|hentai|xxx")
fix={"i":"I","i'm":"I'm","i'll":"I'll","i've":"I've","i'd":"I'd"}
hing="karu karun karun karlo krna hu hoon ho ja jao jana aao aana aaya gaya gayi gaye wala wali wale lena dena de le liya diya milna milte milenge baat samajh bolna raho rehna rehta hua hui hue kitna kitne itna mila dil pyaar zindagi subah shaam khush hai hain nahi nahin kya kyun kaise kab kahan kaun acha accha theek thik haan bhai yaar yar matlab bas abhi kal aaj raat din ghar kaam karo karna karta karti karte kar raha rahi rahe tha thi hoga hogi mujhe tumhe tujhe aap aapka aapki tum tumhara mera meri mere tera teri hum humara unka uska iska woh yeh ye wo aur lekin magar phir fir bhi toh sirf bahut bohot thoda zyada jaldi pata chalo chal dekho dekh suno bolo batao bata kuch sab log paisa paise khana pani chai dost mast sahi galat zaroor shukriya dhanyavaad namaste salaam inshallah mashallah ji haanji arre are waise isliye kyunki agar warna jab tab yahan wahan andar bahar upar neeche saath baad pehle Lucknow Delhi Mumbai India WhatsApp Instagram".split()
seen=set();out=[]
ws=[w for w in top_n_list('en',42000) if re.fullmatch(r"[a-z]+('[a-z]+)?",w) and not bad.search(w)]
ws=[w for i,w in enumerate(ws) if len(w)>2 or w in "a i am an as at be by do go he hi if in is it me my no of oh ok on or so to up us we".split()]
for i,w in enumerate(ws):
    if i==1500:
        for h in hing:
            if h.lower() not in seen: seen.add(h.lower());out.append(h)
    w2=fix.get(w,w)
    if w2.lower() in seen: continue
    seen.add(w2.lower());out.append(w2)
prop="monday tuesday wednesday thursday friday saturday sunday january february april june july august september october november december english hindi urdu india indian america american london google youtube facebook lucknow delhi mumbai".split()
out=[w.capitalize() if w in prop else w for w in out]
open('assets/words.txt','w').write('\n'.join(out));print(len(out),'words')
# ---- emoji
g=json.load(open('/tmp/ej/package/data-by-group.json'));L=[]
for x in g: L.append(' '.join(e['emoji'] for e in x['emojis'] if float(e['emoji_version'])<=15.1)); print(x['name'],len(x['emojis']))
open('assets/emoji.txt','w').write('\n'.join(L))
