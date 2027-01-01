#!/usr/bin/env python3
"""Home screen pictures: writes pic0.dds and pic1.dds, 3840x2160 BC7 (mode 6), from background.png."""
import pathlib,struct,io
import numpy as np
from PIL import Image
H=pathlib.Path(__file__).parent
bg=Image.open(H/'background.png').convert('RGB')
W,h=3840,2160
s=max(W/bg.width,h/bg.height);big=bg.resize((round(bg.width*s),round(bg.height*s)),Image.LANCZOS)
x,y=(big.width-W)//2,(big.height-h)//2;big=big.crop((x,y,x+W,y+h))
p=np.asarray(big).astype(np.float32).reshape(h//4,4,W//4,4,3).transpose(0,2,1,3,4).reshape(-1,16,3)
WEIGHTS=np.array([0,4,9,13,17,21,26,30,34,38,43,47,51,55,60,64])
def encode(p):
    n=len(p);m=p.mean(1,keepdims=True);d=p-m
    _,v=np.linalg.eigh(np.einsum('nij,nik->njk',d,d));a=v[:,:,2]
    t=np.einsum('nij,nj->ni',d,a);e=[m[:,0]+a*t.min(1)[:,None],m[:,0]+a*t.max(1)[:,None]]
    best=np.full(n,np.inf);out=[np.zeros((n,3),int),np.zeros((n,3),int),np.zeros((n,16),int)]
    for step in range(3):
        # alpha is 255, which needs both low bits set
        q=[np.clip(np.round((c-1)/2),0,127).astype(int) for c in e]
        c0,c1=q[0]*2+1,q[1]*2+1
        pal=((64-WEIGHTS)[None,:,None]*c0[:,None]+WEIGHTS[None,:,None]*c1[:,None]+32)>>6
        dist=((p[:,:,None]-pal[:,None])**2).sum(3);i=dist.argmin(2);err=dist.min(2).sum(1)
        b=err<best;best[b]=err[b]
        for o,s_ in zip(out,(q[0],q[1],i)):o[b]=s_[b]
        # least squares ends for these indices
        f=WEIGHTS[i]/64.;g=1-f;aa=(g*g).sum(1);bb=(f*g).sum(1);cc=(f*f).sum(1);det=aa*cc-bb*bb;ok=det>1e-6;det=np.where(ok,det,1)
        r0=np.einsum('ni,nij->nj',g,p);r1=np.einsum('ni,nij->nj',f,p)
        e=[np.where(ok[:,None],(cc[:,None]*r0-bb[:,None]*r1)/det[:,None],e[0]),np.where(ok[:,None],(aa[:,None]*r1-bb[:,None]*r0)/det[:,None],e[1])]
    a0,a1,i=out;flip=i[:,0]>7;a0[flip],a1[flip]=a1[flip].copy(),a0[flip].copy();i[flip]=15-i[flip]
    lo=np.zeros(n,np.uint64);hi=np.zeros(n,np.uint64);at=0
    def put(v,bits):
        nonlocal at,lo,hi
        v=v.astype(np.uint64)
        if at<64:
            lo|=v<<np.uint64(at)
            if at+bits>64:hi|=v>>np.uint64(64-at)
        else:hi|=v<<np.uint64(at-64)
        at+=bits
    one=np.ones(n,int)
    put(one*64,7)
    for c in range(3):put(a0[:,c],7);put(a1[:,c],7)
    put(one*127,7);put(one*127,7);put(one,1);put(one,1);put(i[:,0],3)
    for k in range(1,16):put(i[:,k],4)
    assert at==128
    return np.stack([lo,hi],1).astype('<u8').tobytes()
data=b''.join(encode(p[k:k+20000]) for k in range(0,len(p),20000))
head=struct.pack('<4s7I44x',b'DDS ',124,0x81007,h,W,W*h,1,1)+struct.pack('<2I4s20x',32,4,b'DX10')+struct.pack('<I16x',0x1000)+struct.pack('<5I',98,3,0,1,0)
assert len(head)==148
for n in('pic0.dds','pic1.dds'):(H/n).write_bytes(head+data)
r=np.asarray(Image.open(io.BytesIO(head+data)).convert('RGB')).astype(float)
print('bytes',len(head+data),'PSNR %.1f dB'%(10*np.log10(255**2/((r-np.asarray(big))**2).mean())))
