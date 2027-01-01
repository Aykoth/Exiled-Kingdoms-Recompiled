#!/usr/bin/env python3
"""The port's own artwork, drawn entirely by this script: no picture, logo or character of the original game is used.
usage: make.py OUTPUT_DIR [scale]   writes background.png (3840x2160), background-plain.png (no title) and icon0.png (512x512)"""
import sys,pathlib
import numpy as np
from PIL import Image,ImageDraw,ImageFilter,ImageFont
H=pathlib.Path(__file__).parent
W,T=3840,2160
rng=np.random.default_rng(41)
def noise(w,h,cells,octaves=5,seed=0):
    r=np.random.default_rng(seed);o=np.zeros((h,w),np.float32);a=1;s=0
    for k in range(octaves):
        cw=max(2,int(cells*2**k));ch=max(2,int(cw*h/w)+1)
        n=Image.fromarray(r.random((ch,cw)).astype(np.float32)).resize((w,h),Image.BICUBIC);o+=np.asarray(n)*a;s+=a;a*=.5
    return o/s
def ridge(w,base,height,seed,rough=9,detail=.55):
    r=np.random.default_rng(seed);x=np.linspace(0,1,w);y=np.zeros(w);a=1;s=0;f=3
    for k in range(rough):
        p=r.random(int(f)+3);t=x*f;i=t.astype(int);u=t-i;y+=a*(p[i]*(1-u)+p[i+1]*u);s+=a;a*=detail;f*=2
    return base-height*(y/s)
def lerp(a,b,t):return a+(b-a)*t
def scene(w,h,sun=(.33,.47),seed=5,castle_x=.33,figure_x=.71,figure=1.0):
    y=np.linspace(0,1,h)[:,None];x=np.linspace(0,1,w)[None,:];asp=w/h
    stops=[(0,(10,18,38)),(.28,(28,44,78)),(.45,(98,72,104)),(.56,(206,112,84)),(.66,(247,178,110)),(1,(247,190,130))]
    img=np.stack([np.interp(y[:,0],[s[0] for s in stops],[s[1][c] for s in stops]) for c in range(3)],-1)[:,None,:].repeat(w,1).astype(np.float32)
    d=np.hypot((x-sun[0])*asp,y-sun[1])
    glow=np.exp(-(d/.42)**2)[...,None];img+=glow*np.array([90,52,20])
    # clouds: long streaks, lit from below by the sun
    c=noise(w,h*1,5,6,seed+1);streak=np.asarray(Image.fromarray(noise(w//3,h,3,6,seed+2)).resize((w,h),Image.BICUBIC))
    c=np.clip((.45*c+.55*streak-.5)*5.5,0,1)*np.clip(1.25-y*1.7,0,1)
    light=np.clip(1-d/.95,0,1)[...,None]
    img=img*(1-.62*c[...,None])+.62*c[...,None]*(np.array([40,42,72])*(1-light)+np.array([255,160,112])*light)
    st=rng.random((h,w))>.99985;star=np.asarray(Image.fromarray((st*255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(w/2600))).astype(np.float32)
    img+=(star*3*np.clip(.42-y,0,1)*2)[...,None]*(1-c[...,None])
    disc=np.clip((.088-d)*h/3,0,1)[...,None];img=img*(1-disc)+disc*np.array([255,232,186])
    # ranges, far to near
    yy=np.arange(h)[:,None]
    layers=[(.60,.22,11,(150,96,112),.60),(.66,.24,12,(104,72,102),.55),(.735,.25,13,(62,52,86),.5),(.82,.22,14,(34,36,66),.5)]
    for k,(b,hh,s,col,rough) in enumerate(layers):
        r=ridge(w,b*h,hh*h,seed+s,10,rough)
        if k==2:keep=r.copy()
        m=np.clip(yy-r[None,:],0,1)[...,None]
        depth=np.clip((yy-r[None,:])/(h*.22),0,1)[...,None]
        tex=(noise(w,h,18*(k+1),4,seed+20+k)-.5)[...,None]*16
        fog=np.array([236,150,112])*(1-.17*k)
        body=np.array(col)+tex;body=body*(1-.55*depth**1.4)+fog*.55*depth**1.4
        img=img*(1-m)+m*body
    return img,keep
def castle(d,cx,base,u,fill):
    """A ruined keep: broken towers of a kingdom left behind."""
    def tower(x,w,t,top):
        x0,x1=cx+x*u-w*u/2,cx+x*u+w*u/2;d.rectangle([x0,base-t*u,x1,base+u*3],fill=fill)
        if top=='roof':d.polygon([(x0-w*u*.12,base-t*u),(x1+w*u*.12,base-t*u),((x0+x1)/2,base-t*u-w*u*1.7)],fill=fill)
        elif top=='teeth':
            n=4;s=(x1-x0)/(2*n-1);[d.rectangle([x0+2*i*s,base-t*u-s*1.2,x0+(2*i+1)*s,base-t*u],fill=fill) for i in range(n)]
        else:d.polygon([(x0,base-t*u),(x0,base-t*u-w*u*.9),(x0+w*u*.3,base-t*u-w*u*.35),(x0+w*u*.55,base-t*u-w*u*.7),(x1,base-t*u)],fill=fill)
    tower(0,1.5,3.6,'teeth');tower(-1.2,.8,4.6,'roof');tower(1.15,.75,4.0,'broken');tower(-2.3,.7,2.6,'roof');tower(2.25,.65,2.3,'teeth');tower(.35,.55,5.6,'roof')
    d.rectangle([cx-2.6*u,base-1.5*u,cx+2.5*u,base+3*u],fill=fill)
def wanderer(img,x,ground,s):
    """One cloaked traveller seen from behind, with a staff and a sword; rim of evening light on the left."""
    w,h=img.size;q=Image.new('L',(w,h),0);d=ImageDraw.Draw(q);P=lambda a:[(x+u*s,ground-v*s) for u,v in a]
    cloak=[(-.10,1.60),(-.20,1.50),(-.27,1.28),(-.31,.95),(-.38,.52),(-.50,.16),(-.42,.12),(-.33,.17),(-.24,.08),(-.12,.13),(0,.06),(.12,.13),(.21,.09),(.33,.20),(.56,.17),(.78,.30),(.60,.46),(.42,.62),(.33,.98),(.28,1.28),(.21,1.50),(.10,1.60)]
    d.polygon(P(cloak),fill=255);d.polygon(P([(-.17,.2),(-.19,-.02),(-.30,-.05),(-.02,-.05),(-.04,.2)]),fill=255);d.polygon(P([(.05,.2),(.06,-.02),(.00,-.05),(.24,-.05),(.18,.2)]),fill=255)
    hood=[(-.02,1.98),(-.12,1.93),(-.175,1.82),(-.18,1.68),(-.13,1.56),(.13,1.56),(.18,1.68),(.17,1.82),(.10,1.94)]
    d.polygon(P(hood),fill=255)
    d.line(P([(-.62,-.05),(-.55,2.12)]),fill=255,width=max(2,int(.045*s)))                   # staff
    d.polygon(P([(-.27,1.30),(-.60,1.12),(-.62,1.00),(-.52,1.00),(-.30,1.08)]),fill=255)     # arm
    d.line(P([(-.61,2.06),(-.70,2.22),(-.62,2.36),(-.50,2.34),(-.45,2.22)]),fill=255,width=max(2,int(.04*s)),joint='curve')
    d.line(P([(.30,1.62),(-.12,.98)]),fill=255,width=max(2,int(.05*s)));d.line(P([(.21,1.66),(.35,1.50)]),fill=255,width=max(2,int(.045*s))) # sword on the back
    q=q.filter(ImageFilter.GaussianBlur(s*.006));m=np.asarray(q).astype(np.float32)/255
    a=np.asarray(img).astype(np.float32)
    shift=max(2,int(s*.022));edge=np.clip(m-np.roll(m,shift,1),0,1)*m
    body=np.array([17,18,34])+np.array([250,150,96])*edge[...,None]*.95
    return Image.fromarray(np.uint8(np.clip(a*(1-m[...,None])+body*m[...,None],0,255)))
def ground(img,seed,right=True):
    w,h=img.size;a=np.asarray(img).astype(np.float32);x=np.linspace(0,1,w)
    g=ridge(w,.985*h,.05*h,seed,11,.6)
    cliff=np.interp(x,[0,.42,.50,.58,.66,.8,1] if right else [0,1],[.10,.06,.02,-.045,-.10,-.125,-.17] if right else [0,0])*h
    g=g+cliff
    m=np.clip(np.arange(h)[:,None]-g[None,:],0,1)[...,None];t=(noise(w,h,60,5,seed+3)-.5)[...,None]*20
    dep=np.clip((np.arange(h)[:,None]-g[None,:])/(h*.012),0,1)[...,None]
    a=a*(1-m)+m*(np.array([16,18,33])+t*.7+np.array([120,66,48])*(1-dep)*.75)
    return Image.fromarray(np.uint8(np.clip(a,0,255))),g
FONT=str(H/'Cinzel.ttf')
def font(size,weight):
    f=ImageFont.truetype(FONT,size);f.set_variation_by_axes([weight]);return f
def width(t,f,sp):return sum(f.getlength(c) for c in t)+sp*(len(t)-1)
def spaced(d,xy,t,f,sp,fill):
    x,y=xy
    for c in t:d.text((x,y),c,font=f,fill=fill,anchor='ls');x+=f.getlength(c)+sp
def metal(img,box_x,base,t,f,sp,top,bottom,glow=(255,170,110)):
    """Letters of worn silver, with a dark halo so they stay readable."""
    w,h=img.size;m=Image.new('L',(w,h),0);spaced(ImageDraw.Draw(m),(box_x,base),t,f,sp,255);s=f.size
    a=np.asarray(img).astype(np.float32);M=np.asarray(m).astype(np.float32)[...,None]/255
    halo=np.asarray(m.filter(ImageFilter.GaussianBlur(s*.16))).astype(np.float32)[...,None]/255;a*=1-np.clip(halo*1.25,0,.72)
    g=np.clip((np.arange(h)-(base-s*.72))/(s*.74),0,1)[:,None,None];col=np.array(top)*(1-g)+np.array(bottom)*g
    k=max(1,int(s*.012));mm=M[...,0];up=np.clip(mm-np.roll(mm,k,0),0,1)[...,None];dn=np.clip(mm-np.roll(mm,-k,0),0,1)[...,None]
    col=col+(noise(w,h,90,4,77)-.5)[...,None]*46;col=col+up*70-dn*80
    return Image.fromarray(np.uint8(np.clip(a*(1-M)+col*M,0,255)))
def crown(img,cx,cy,s,col=(226,96,66)):
    """The port's own mark: a broken crown."""
    q=Image.new('L',img.size,0);d=ImageDraw.Draw(q);P=lambda a:[(cx+u*s,cy-v*s) for u,v in a]
    d.polygon(P([(-1,0),(-1.12,.78),(-.62,.36),(-.42,.98),(-.12,.44),(-.03,.60),(-.14,.22),(-.02,0)]),fill=255)
    d.polygon(P([(.10,.03),(.0,.22),(.13,.62),(.20,.46),(.50,.94),(.66,.34),(1.16,.70),(1.0,-.06)]),fill=255)
    d.polygon(P([(-1,-.10),(-.04,-.10),(-.10,-.27),(-1,-.27)]),fill=255);d.polygon(P([(.08,-.09),(1.0,-.17),(.99,-.34),(.04,-.26)]),fill=255)
    q=q.filter(ImageFilter.GaussianBlur(s*.008));a=np.asarray(img).astype(np.float32);M=np.asarray(q).astype(np.float32)[...,None]/255
    halo=np.asarray(q.filter(ImageFilter.GaussianBlur(s*.22))).astype(np.float32)[...,None]/255;a*=1-np.clip(halo,0,.6)
    g=np.clip((np.arange(img.size[1])-(cy-s))/(1.4*s),0,1)[:,None,None];c=np.array([255,176,120])*(1-g)+np.array(col)*g
    return Image.fromarray(np.uint8(np.clip(a*(1-M)+c*M,0,255)))
def title(img,cx,base,size,stacked):
    big=font(size,700);small=font(int(size*.40),600)
    if stacked:
        for i,t in enumerate(('EXILED','KINGDOMS')):
            f=big;sp=size*.03;w=width(t,f,sp)
            if i==0:f=font(int(size*1.0),700)
            img=metal(img,cx-width(t,f,sp)/2,base+i*size*.98,t,f,sp,(250,246,240),(150,158,178))
        end=base+size*.98;full=width('KINGDOMS',big,size*.03)
    else:
        t='EXILED KINGDOMS';sp=size*.03;full=width(t,big,sp);img=metal(img,cx-full/2,base,t,big,sp,(250,246,240),(150,158,178));end=base
    t='RECOMPILED';sp=size*.17;w=width(t,small,sp);yb=end+size*.62
    img=metal(img,cx-w/2,yb,t,small,sp,(255,190,130),(222,92,62))
    d=ImageDraw.Draw(img);y=yb-small.size*.36;gap=size*.22;t=max(2,int(size*.018))
    for s in(-1,1):
        a,b=cx+s*(w/2+gap),cx+s*full/2
        if s*(b-a)>size*.15:d.line([(a,y),(b,y)],fill=(232,130,90),width=t)
    return img
def background():
    img,keep=scene(W,T);im=Image.fromarray(np.uint8(np.clip(img,0,255)))
    q=im.copy();cx=int(.335*W);castle(ImageDraw.Draw(q),cx,keep[cx-150:cx+150].min()+40,58,(46,40,70));im=Image.blend(im,q,.93)
    im,g=ground(im,31);fx=int(.735*W);im=wanderer(im,fx,g[fx-60:fx+60].mean()+14,430)
    a=np.asarray(im).astype(np.float32);y,x=np.mgrid[0:T,0:W];v=1-.42*np.clip(np.hypot((x/W-.5)*1.25,(y/T-.5)*1.15)-.32,0,1)*1.6
    a=a*v[...,None]+rng.normal(0,1.6,(T,W,1));return Image.fromarray(np.uint8(np.clip(a,0,255)))
def icon():
    S=2048;img,keep=scene(S,S,(.5,.40),23);im=Image.fromarray(np.uint8(np.clip(img*.80,0,255)))
    im,g=ground(im,37,False);im=crown(im,S*.5,S*.36,S*.255);im=title(im,S/2,S*.635,int(S*.153),True)
    a=np.asarray(im).astype(np.float32);y,x=np.mgrid[0:S,0:S];v=1-.5*np.clip(np.hypot(x/S-.5,y/S-.5)-.42,0,1)*1.8;a*=v[...,None]
    im=Image.fromarray(np.uint8(np.clip(a,0,255)));d=ImageDraw.Draw(im);d.rectangle([26,26,S-27,S-27],outline=(214,120,86),width=7);return im.resize((512,512),Image.LANCZOS)
if __name__=='__main__':
    OUT=pathlib.Path(sys.argv[1]);OUT.mkdir(parents=True,exist_ok=True)
    b=background();b.save(OUT/'background-plain.png');title(b,W*.335,T*.24,250,True).save(OUT/'background.png');icon().save(OUT/'icon0.png')
