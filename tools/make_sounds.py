"""Cuts the key sounds from CC0 typewriter recordings. Usage: make_sounds.py <Nostos checkout> <SoundType checkout> <out dir>"""
import sys,glob,subprocess,wave,numpy as np
N,S,OUT=sys.argv[1:4];SR=44100
def rd(f): return np.frombuffer(subprocess.run(['ffmpeg','-v','error','-i',f,'-ac','1','-ar',str(SR),'-f','f32le','-'],capture_output=True,check=True).stdout,np.float32).astype(float)
def warm(y):
    """A little more body and less fizz, since the microphones sat close and phone speakers are bright."""
    n=len(y)+4096;f=np.fft.rfftfreq(n,1/SR);g=1+.9/(1+(f/900)**2);g/=np.sqrt(1+(f/9500)**4);g*=1/(1+(110/np.maximum(f,1))**4)
    return np.fft.irfft(np.fft.rfft(y,n)*g,n)[:len(y)]
def onset(y,lead=.007):
    """Start right at the strike, so the sound lands with the finger."""
    e=np.sqrt(np.convolve(y**2,np.ones(66)/66,'same'));i=int(np.argmax(e>.22*e.max()));return y[max(0,i-int(lead*SR)):]
def fade(y,d,tail):
    y=y[:int(d*SR)].copy();a=60;y[:a]*=np.linspace(0,1,a);k=min(len(y),int(tail*SR));y[-k:]*=np.linspace(1,0,k)**2;return y
def level(y,loud,peak=.89):
    r=np.sqrt(np.convolve(y**2,np.ones(1764)/1764,'same').max());y=y*loud/r;m=np.abs(y).max()
    return np.tanh(y/peak)*peak if m>peak*.8 else y
def save(n,y):
    w=wave.open(f'{OUT}/{n}.wav','wb');w.setparams((1,2,SR,0,'NONE',''));w.writeframes((np.clip(y,-1,1)*32767).astype('<i2').tobytes());w.close()
O=N+'/Nostos.Frontend/public/audio/typewriter/olivetti-lettera-22/';H=S+'/assets/packs/BigSoundBank-HermesPrecisa305/';C=S+'/assets/packs/Freesound-SmithCorona/'
def pick(fs,n=8):
    """The n strikes closest to the machine's typical length and tone: drops stray double hits and scrapes."""
    c=[]
    for f in fs:
        y=fade(onset(warm(rd(f))),.17,.09);e=y**2;p=np.abs(np.fft.rfft(y))**2;q=np.fft.rfftfreq(len(y),1/SR)
        late=e[int(.09*SR):].sum()/e.sum();c.append((y,np.log((p*q).sum()/p.sum()),late))
    m=np.median([x[1] for x in c]);l=np.median([x[2] for x in c])
    c.sort(key=lambda x:abs(x[1]-m)*2+abs(x[2]-l)*4);return [x[0] for x in c[:n]]
olk=[O+f'key-{i}.mp3' for i in range(1,13)];hek=sorted(glob.glob(H+'normal/*.wav'));smk=sorted(glob.glob(C+'normal/*.wav'))
def one(pat,alt): f=sorted(glob.glob(pat));return f[0] if f else alt
for tag,ks,sp,bk in (('olivetti',olk,O+'space.mp3',O+'backspace.mp3'),('hermes',hek,one(H+'space/*.wav',O+'space.mp3'),one(H+'backspace/*.wav',O+'backspace.mp3')),('smith',smk,one(C+'space/*.wav',O+'space.mp3'),one(C+'backspace/*.wav',O+'backspace.mp3'))):
    L=.20;k=pick(ks);print(tag,len(ks),'strikes, kept',len(k))
    for i,y in enumerate(k): save(f'{tag}{i+1}',level(y,L))
    save(tag+'_space',level(fade(onset(warm(rd(sp))),.22,.1),L*.8));save(tag+'_back',level(fade(onset(warm(rd(bk))),.18,.09),L*.72))
ret=level(warm(rd(O+'return.mp3'))[int(.035*SR):],.17);bell=rd(sorted(glob.glob(S+'/assets/packs/SoundType-EnterDing/enter/ding-20*.wav'))[0]);bell=onset(bell);bell=bell/np.abs(bell).max()*.30
n=int(1.45*SR);y=np.zeros(n);y[:min(n,len(ret))]+=ret[:n];y[:min(n,len(bell))]+=bell[:n];save('ret',fade(y/max(1,np.abs(y).max()/.89),1.45,.25))
