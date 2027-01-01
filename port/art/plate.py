#!/usr/bin/env python3
"""The port's own sign. usage: plate.py OUTPUT_DIR   writes icon0.png. background.png holds the same sign over a picture supplied by the user."""
import sys,pathlib
import numpy as np
from PIL import Image
import lettering as make
def _blur(a,r):
    n=int(r*3)+1;x=np.arange(-n,n+1);k=np.exp(-x*x/(2*r*r));k/=k.sum()
    for ax in(0,1):
        p=np.pad(a,[(n,n) if i==ax else (0,0) for i in range(2)],'edge');a=np.apply_along_axis(lambda v:np.convolve(v,k,'valid'),ax,p)
    return a.astype(np.float32)
def own_plate(w,h):
    """The port's own sign: dark slate with an ember line."""
    r=np.random.default_rng(9);n=_blur(r.standard_normal((h,w)).astype(np.float32),3);n/=n.std();m=_blur(r.standard_normal((h//8+1,w//8+1)).astype(np.float32),8);m/=m.std()
    m=np.asarray(Image.fromarray(m).resize((w,h),Image.BICUBIC));p=np.array([27,29,44])+(n*1.6+m*3.2)[...,None]*np.array([1,1,1.15])
    y,x=np.mgrid[0:h,0:w];e=np.minimum(np.minimum(x,w-1-x),np.minimum(y,h-1-y));p=p*(.62+.38*np.clip(e/(h*.22),0,1))[...,None]
    t=h/560
    for a,b,c in((0,5,(12,12,20)),(5,13,(226,124,78)),(13,17,(110,52,38)),(30,33,(150,82,60))):
        k=((e>=a*t)&(e<b*t))[...,None];p=np.where(k,np.array(c),p)
    return p.astype(np.float32)
if __name__=='__main__':
    OUT=pathlib.Path(sys.argv[1]);OUT.mkdir(parents=True,exist_ok=True)
    S=2048;o=np.zeros((S,S,3),np.float32);w,h=1960,1800;o[(S-h)//2:(S+h)//2,(S-w)//2:(S+w)//2]=own_plate(w,h)
    im=make.crown(Image.fromarray(np.uint8(np.clip(o,0,255))),S*.5,S*.415,S*.20);im=make.title(im,S/2,S*.62,int(S*.126),True);im.resize((512,512),Image.LANCZOS).save(OUT/'icon0.png')
