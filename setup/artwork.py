"""Makes the enhanced artwork (4x) from the player's own copy of the game. The game file is only read.

Steps: cut the pictures into pieces and lay them on pages; enlarge the pages with Real-ESRGAN, a separate program that
needs a graphics card with Vulkan; put the pictures together again, with the colours of the originals, as BC7 textures in
enhanced-art.pak (format: port/hd.inc). Stopped half-way, it goes on with the page where it was.
Without the window: artwork.py GAME FOLDER [--ai PROGRAM]"""
import argparse
import collections
import ctypes
import hashlib
import io
import json
import os
import re
import shutil
import struct
import subprocess
import sys
import time
import zipfile
from multiprocessing import Pool, freeze_support
from pathlib import Path

import numpy as np
from PIL import Image

Image.MAX_IMAGE_PIXELS=None
NAME="enhanced-art.pak";MODEL="realesrgan-x4plus";NEED=15<<30 # free space for everything in between
PAD=12;PAGE=2048;S=4;GUT=4;MAX=250;ONE=PAGE*PAGE*21//16
HERE=Path(getattr(sys,"_MEIPASS",Path(__file__).resolve().parent))
WIN=os.name=="nt"
class Stopped(Exception):pass
# ---- cutting into pieces
def bleed(a):
    rgb=a[...,:3].astype(np.float32);done=a[...,3]>=40
    if done.all():return a[...,:3]
    src=np.dstack([rgb*done[...,None],done.astype(np.float32)]);res=rgb*done[...,None]
    for r in(1,2,4,8,16,32,64):
        q=np.pad(src,((r+1,r),(r+1,r),(0,0))).astype(np.float64).cumsum(0).cumsum(1);k=2*r+1
        b=(q[k:,k:]-q[:-k,k:]-q[k:,:-k]+q[:-k,:-k])/k**2
        new=(b[...,3]>1e-4)&~done;res[new]=(b[...,:3][new]/b[...,3:][new]);done=done|new
        if done.all():break
    return np.uint8(np.clip(res,0,255))
def boxes(al):
    """Rectangles around the separate things in a picture (things closer than about 6 pixels stay together)."""
    h,w=al.shape;H,W=(h+3)//4,(w+3)//4;c=np.pad(al,((0,H*4-h),(0,W*4-w))).reshape(H,4,W,4).any((1,3))
    p=np.pad(c,1);c=p[1:-1,1:-1]|p[:-2,1:-1]|p[2:,1:-1]|p[1:-1,:-2]|p[1:-1,2:];c=c.copy();out=[]
    for y,x in np.argwhere(c):
        if not c[y,x]:continue
        q=[(y,x)];c[y,x]=False
        for a,b in q:
            for y2,x2 in((a+1,b),(a-1,b),(a,b+1),(a,b-1)):
                if 0<=y2<H and 0<=x2<W and c[y2,x2]:c[y2,x2]=False;q.append((y2,x2))
        q=np.array(q);x0,y0,x1,y1=q[:,1].min()*4,q[:,0].min()*4,min(w,q[:,1].max()*4+4),min(h,q[:,0].max()*4+4)
        s=al[y0:y1,x0:x1]
        if s.any():
            ys,xs=np.where(s);out.append(tuple(int(v) for v in(x0+xs.min(),y0+ys.min(),x0+xs.max()+1,y0+ys.max()+1)))
    # a rectangle inside another one is already covered
    return [r for r in out if not any(o!=r and o[0]<=r[0] and o[1]<=r[1] and o[2]>=r[2] and o[3]>=r[3] for o in out)]
def one(n):
    a=np.asarray(Image.open(io.BytesIO(zipfile.ZipFile(G).read(n))).convert('RGBA'));h,w=a.shape[:2]
    al=a[...,3]>8
    if not al.any() or w*h<400:return n,(w,h),None,[]
    rgb=bleed(a);P=[]
    for x0,y0,x1,y1 in boxes(al):
        X0,Y0,X1,Y1=x0-PAD,y0-PAD,x1+PAD,y1+PAD
        yi=np.clip(np.arange(Y0,Y1),0,h-1);xi=np.clip(np.arange(X0,X1),0,w-1)
        P.append(((x0,y0,x1,y1),rgb[np.ix_(yi,xi)]))
    return n,(w,h),hashlib.sha256(a.tobytes()+str(a.shape).encode()).hexdigest(),P
def rank(n):return next((i for i,p in enumerate(('data/tmx/','data/ui/','data/graphics/','data/sprites/composite/')) if n.startswith(p)),5)
def start(game,work):
    """Runs first in every helper process."""
    global G,WORK,pics,FLAT
    G,WORK=game,work;f=WORK+'/pieces.json';pics=json.load(open(f)) if os.path.exists(f) else {};FLAT=flat_tiles()
def flow(pool,job,items,ahead):
    """Results in order, never more than a few waiting: they are large."""
    q=collections.deque()
    for i in items:
        q.append(pool.apply_async(job,(i,)))
        if len(q)>=ahead:yield q.popleft().get()
    while q:yield q.popleft().get()
def prepare(game,work,pool,tell):
    names=[n for n in zipfile.ZipFile(game).namelist() if n.startswith('data/') and n.lower().endswith('.png') and '/fonts/' not in n and '/icon_' not in n and 'mouse' not in n]
    names.sort(key=lambda n:(rank(n),n));os.makedirs(work+'/in',exist_ok=True)
    same={};pics={};page=None;no=-1;x=y=row=0
    def flush():
        if page is not None:Image.fromarray(page[:y+row]).save(f'{work}/in/{no:04d}.png',compress_level=1)
    for i,(n,size,key,P) in enumerate(flow(pool,one,names,12)):
        tell(i,len(names))
        if key is None:continue
        if key in same:pics[n]={'same':same[key]};continue
        same[key]=n;L=[]
        for box,im in sorted(P,key=lambda p:-p[1].shape[0]):
            h,w=im.shape[:2]
            if w>PAGE or h>PAGE:
                flush();no+=1;page=im;x=0;y=0;row=h;L.append((*box,no,PAD,PAD));flush();page=None;continue
            if page is not None and x+w>PAGE:x=0;y+=row;row=0
            if page is None or y+h>PAGE:
                flush();no+=1;page=np.zeros((PAGE,PAGE,3),np.uint8);x=y=row=0
            page[y:y+h,x:x+w]=im;L.append((*box,no,x+PAD,y+PAD));x+=w;row=max(row,h)
        pics[n]={'size':size,'parts':L}
    flush()
    with open(work+'/pieces.part','w') as f:json.dump(pics,f)
    os.replace(work+'/pieces.part',work+'/pieces.json') # last: its presence means that this step is complete
# ---- enlarging
def find_ai(given=None):
    n='realesrgan-ncnn-vulkan'+('.exe' if WIN else '')
    for p in([Path(given),Path(given)/n] if given else [])+[HERE/'ai'/n]:
        if p.is_file():return str(p)
    raise ValueError('Real-ESRGAN was not found. Put realesrgan-ncnn-vulkan with its folder "models" into the folder "ai" beside this program.')
def enlarge_pages(ai,work,tell,stopped):
    todo=sorted(f[:-4] for f in os.listdir(work+'/in') if f.endswith('.png'));os.makedirs(work+'/pages',exist_ok=True)
    env=dict(os.environ);env.pop('LD_LIBRARY_PATH',None)            # the graphics driver needs the system's own libraries
    if not WIN and 'LD_LIBRARY_PATH_ORIG' in env:env['LD_LIBRARY_PATH']=env['LD_LIBRARY_PATH_ORIG']
    for i,n in enumerate(todo):
        tell(i,len(todo));out=f'{work}/pages/{n}.npy'
        if os.path.exists(out):continue
        part=work+'/part.png'
        with open(work+'/ai.log','wb') as log:
            try:p=subprocess.Popen([ai,'-i',os.path.abspath(f'{work}/in/{n}.png'),'-o',os.path.abspath(part),'-n',MODEL,'-s',str(S)],cwd=os.path.dirname(ai),env=env,stdin=subprocess.DEVNULL,stdout=log,stderr=log,**({'creationflags':0x08000000} if WIN else {}))
            except OSError as e:raise ValueError(f'Real-ESRGAN could not be started: {e}') from e
            while p.poll() is None:
                if stopped():p.kill();p.wait();raise Stopped()
                time.sleep(.2)
        text=open(work+'/ai.log','rb').read().decode('utf8','replace')
        size=Image.open(f'{work}/in/{n}.png').size
        try:a=np.asarray(Image.open(part).convert('RGB')) if p.returncode==0 else None
        except OSError:a=None
        if a is None or a.shape[:2]!=(size[1]*S,size[0]*S) or a.max()==0:
            last=[l for l in re.split(r'[\r\n]+',text) if l.strip() and not re.fullmatch(r'\s*[\d.,]+%\s*',l)][-3:]
            raise ValueError('The enlarger did not work on this PC. It needs a graphics card with Vulkan and a current driver.\n'+'\n'.join(last))
        np.save(work+'/part.npy',a);os.replace(work+'/part.npy',out);os.remove(part)
# ---- putting together
KEEP={'data/ui/uiskin.png','data/graphics/portraits/female/60.png','data/graphics/portraits/female/21.png'} # small frames and letters, which must stay exact
soft_kind=lambda n:'/effects/' in n or '/projectiles/' in n
def key(a):
    p=np.ascontiguousarray(a).view('<u4').reshape(-1).astype(np.uint64);i=np.arange(1,len(p)+1,dtype=np.uint64)
    m=i*np.uint64(0x9E3779B97F4A7C15);m^=m>>np.uint64(29);m|=np.uint64(1)
    return int(((p+np.uint64(1))*m).sum(dtype=np.uint64))
def up(a,how=Image.BICUBIC):return np.asarray(Image.fromarray(a.astype(np.float32)).resize((a.shape[1]*S,a.shape[0]*S),how))
def low(a,r):
    q=np.pad(a,((r+1,r),(r+1,r),(0,0)),mode='edge').astype(np.float64).cumsum(0).cumsum(1);k=2*r+1
    return ((q[k:,k:]-q[:-k,k:]-q[k:,:-k]+q[:-k,:-k])/k**2).astype(np.float32)
def cuts(m,x0,y0,x1,y1,out):
    """Separate rectangles without overlap: cut along empty rows and columns."""
    s=m[y0:y1,x0:x1];ys=np.flatnonzero(s.any(1));xs=np.flatnonzero(s.any(0))
    if not len(ys):return
    x0,x1,y0,y1=x0+int(xs[0]),x0+int(xs[-1])+1,y0+int(ys[0]),y0+int(ys[-1])+1
    s=m[y0:y1,x0:x1]
    if (x1-x0)*(y1-y0)>900:
        for ax in(0,1):
            f=s.any(1-ax);g=np.flatnonzero(np.diff(np.concatenate([[1],f.astype(np.int8),[1]])));runs=[(a,b) for a,b in zip(g[::2],g[1::2]) if b-a>=3]
            if runs:
                a,b=max(runs,key=lambda r:r[1]-r[0]);a,b=int(a),int(b)
                if ax==0:cuts(m,x0,y0,x1,y0+a,out);cuts(m,x0,y0+b,x1,y1,out)
                else:cuts(m,x0,y0,x0+a,y1,out);cuts(m,x0+b,y0,x1,y1,out)
                return
    for y in range(y0,y1,MAX):
        for x in range(x0,x1,MAX):out.append((x,y,min(x1,x+MAX),min(y1,y+MAX)))
def flat_tiles():
    """Tile sheets made of 64x32 ground diamonds."""
    import re;z=zipfile.ZipFile(G);r=set()
    for n in z.namelist():
        if n.startswith('data/tmx/') and n.endswith(('.tmx','.tsx')):
            t=z.read(n).decode('utf8','replace')
            for m in re.finditer(r'<tileset[^>]*tilewidth="64" tileheight="32"[^>]*>\s*(?:<[^i][^>]*>\s*)*<image source="([^"]+)"',t):r.add('data/tmx/'+os.path.basename(m[1]))
    return r
def page(i):return np.load(f'{WORK}/pages/{i:04d}.npy',mmap_mode='r')
_zip=None
def original(n):
    global _zip
    if _zip is None:_zip=zipfile.ZipFile(G)
    return np.asarray(Image.open(io.BytesIO(_zip.read(n))).convert('RGBA'))
def layered(n,al):
    """Has this picture shadows or other see-through parts?"""
    clear=(al>.02)&(al<.75);return bool(clear.sum()>.02*(al>.02).sum() or al.max()<=.98)
def enlarge(n,a=None,at=(0,0),layers=None):
    """The whole picture, or the part a of it that begins at the given place."""
    if a is None:a=original(n)
    h,w=a.shape[:2];al=a[...,3].astype(np.float32)/255
    if layers is None:layers=layered(n,al)
    rgb=np.zeros((h*S,w*S,3),np.uint8);parts=[(p[0]-at[0],p[1]-at[1],p[2]-at[0],p[3]-at[1],*p[4:]) for p in pics[n]['parts']]
    for e in(3,0):
        for x0,y0,x1,y1,p,px,py in parts:
            X0,Y0,X1,Y1=max(0,x0-e),max(0,y0-e),min(w,x1+e),min(h,y1+e)
            if X0>=X1 or Y0>=Y1:continue
            q=page(p)
            rgb[Y0*S:Y1*S,X0*S:X1*S]=q[(py+Y0-y0)*S:(py+Y1-y0)*S,(px+X0-x0)*S:(px+X1-x0)*S]
    cub=np.clip(up(al),0,1)
    if soft_kind(n):soft=cub
    else:
        soft=np.clip((cub-.5)*2.2+.5,0,1)
        clear=(al>.02)&(al<.75)
        if layers:
            # shadows and glass: a soft layer of their own, continued under the solid parts so no light rim appears between them
            solid=al>=.75;t=np.where(solid,0,al);m=np.pad(np.where(clear,al,0),2);c=np.pad(clear.astype(np.float32),2);near_t=np.zeros_like(al);near_n=np.zeros_like(al)
            for dy in range(5):
                for dx in range(5):near_t+=m[dy:dy+h,dx:dx+w];near_n+=c[dy:dy+h,dx:dx+w]
            t=np.where(solid,np.where(near_n>2,near_t/np.maximum(near_n,1),0),t)
            body=np.clip((np.clip(up(np.where(solid,al,0)),0,1)-.5)*2.2+.5,0,1);soft=np.maximum(body,np.clip(up(t),0,1))
    if n in FLAT:
        yy,xx=np.mgrid[0:32*S,0:64*S];dia=np.abs((xx+.5)/S-32)/32+np.abs((yy+.5)/S-16)/16;cover=np.clip((1.035-dia)*40,0,1)
        yy,xx=np.mgrid[0:32,0:64];d1=np.abs(xx+.5-32)/32+np.abs(yy+.5-16)/16
        for y in range(0,h-31,32):
            for x in range(0,w-63,64):
                t=al[y:y+32,x:x+64] # a whole diamond, whatever its outermost pixels are: neighbours then meet without a seam
                if t[d1<.9].min()>.98 and t[d1>1.12].max()<.1:soft[y*S:y*S+32*S,x*S:x*S+64*S]=cover
    # the overall colour stays that of the original: only differences wider than about three original pixels are taken back
    o=a[...,:3].astype(np.float32)*al[...,None];small=rgb.reshape(h,S,w,S,3).mean((1,3),dtype=np.float32)
    weight=low(al[...,None],3)+1e-3;d=low(o-small*al[...,None],3)/weight;d=np.where(weight>.02,np.clip(d,-40,40),0)
    fix=np.stack([up(d[...,c],Image.BILINEAR) for c in range(3)],-1);rgb=np.uint8(np.clip(rgb+fix,0,255)+.5)
    if '/portraits/' in n: # faces: the enlarger overdraws some, so no point may go far from the original
        smooth=np.stack([up(bleed(a)[...,c]) for c in range(3)],-1);rgb=np.uint8(np.clip(smooth+np.clip((rgb-smooth)*.75,-20,20),0,255)+.5)
    out=np.dstack([rgb,np.uint8(soft*255+.5)])
    # check: shrunk back it must be the original
    A=out[...,3:].astype(np.float32)/255;back=(out[...,:3]*A).reshape(h,S,w,S,3).mean((1,3));ba=A.reshape(h,S,w,S).mean((1,3));on=(al>.02)|(ba>.02)
    err=float(np.sqrt(((back-o)[on]**2).mean()));col=float(np.abs((back-o)[on].mean(0)).max());cov=float(ba.sum()/max(al.sum(),1e-3))
    return a,out,(err,col,cov)
def sheet(n):
    a=original(n);h,w=a.shape[:2];m=a[...,3]>5
    q=np.pad(m,1);m=q[1:-1,1:-1]|q[:-2,1:-1]|q[2:,1:-1]|q[1:-1,:-2]|q[1:-1,2:]
    r=[];cuts(m,0,0,w,h,r);k=GUT;P=[]
    if '/sprites/' not in n:
        _,big,score=enlarge(n)
        for x0,y0,x1,y1 in r:
            yi=np.clip(np.arange(y0*S-k,y1*S+k),0,h*S-1);xi=np.clip(np.arange(x0*S-k,x1*S+k),0,w*S-1);P.append(((x0,y0,x1,y1),big[np.ix_(yi,xi)]))
    else:   # mostly empty: only the parts with something in them, with room for the filters
        layers=layered(n,a[...,3]/255);E=16;all_=[];g=np.pad(a,((E,E),(E,E),(0,0)))
        for x0,y0,x1,y1 in r:
            _,big,z=enlarge(n,g[y0:y1+2*E,x0:x1+2*E],(x0-E,y0-E),layers);all_.append((*z,(x1-x0)*(y1-y0)))
            P.append(((x0,y0,x1,y1),big[E*S-k:(E+y1-y0)*S+k,E*S-k:(E+x1-x0)*S+k].copy()))
        z=np.array(all_);score=tuple(float(v) for v in(np.sqrt((z[:,0]**2*z[:,3]).sum()/z[:,3].sum()),(z[:,1]*z[:,3]).sum()/z[:,3].sum(),(z[:,2]*z[:,3]).sum()/z[:,3].sum()))
    return n,(w,h),key(a),score,P
def encoder():
    """The BC7 library: made by build.ps1 for Windows, here with the compiler of the PC elsewhere."""
    f=HERE/('bc7.dll' if WIN else 'bc7.so')
    if not f.exists() and not WIN:subprocess.run(['cc','-O3','-msse4.1','-ffp-contract=off','-shared','-fPIC','-o',str(f),str(HERE/'bc7.c'),'-lm'],check=True)
    return ctypes.CDLL(str(f))
def compress(b):
    L=encoder();out=[];a=np.frombuffer(b,np.uint8).reshape(PAGE,PAGE,4)
    for level in range(3):
        o=np.zeros(a.shape[0]*a.shape[1],np.uint8);L.encode(np.ascontiguousarray(a).ctypes.data_as(ctypes.c_void_p),a.shape[1],a.shape[0],o.ctypes.data_as(ctypes.c_void_p));out.append(o.tobytes())
        f=a.astype(np.float32);A=f[...,3:]+.01;H=a.shape[0]//2;c=(f[...,:3]*A).reshape(H,2,H,2,3).sum((1,3))/A.reshape(H,2,H,2,1).sum((1,3))
        a=np.uint8(np.dstack([c,f[...,3].reshape(H,2,H,2).mean((1,3))])+.5)
    return b''.join(out)
class Page:
    def __init__(p,no):p.no=no;p.a=np.zeros((PAGE,PAGE,4),np.uint8);p.rows=[];p.y=0
    def find(p,w,h):
        """The row that wastes least, or a new one; None when it does not fit."""
        best=None
        for r in p.rows:
            if r[2]+w<=PAGE and h<=r[1] and (best is None or r[1]<best[1]):best=r
        if best is not None and best[1]<=h*1.35+16:return best
        if p.y+h<=PAGE:r=[p.y,h,0];p.rows.append(r);p.y+=h;return r
        return best
def pages(source,sheets,rects,report):
    """Pages in order. A few stay open, so that small pieces fill the gaps and a picture's pieces stay near each other."""
    open_=[];ready={};no=out=0
    for n,size,k,score,P in source:
        report[n]=(*score,len(P));first=len(rects)
        for box,im in sorted(P,key=lambda p:-p[1].shape[0]):
            h,w=im.shape[:2]
            for g in reversed(open_):
                r=g.find(w,h)
                if r:break
            else:
                g=Page(no);no+=1;open_.append(g);r=g.find(w,h)
                if len(open_)>4:q=open_.pop(0);ready[q.no]=q.a.tobytes()
            g.a[r[0]:r[0]+h,r[2]:r[2]+w]=im;rects.append((*box,g.no,r[2]+GUT,r[0]+GUT,0));r[2]+=w
        sheets.append((k,*size,first,len(rects)-first))
        while out in ready:yield ready.pop(out);out+=1
    for q in open_:ready[q.no]=q.a.tobytes()
    while out in ready:yield ready.pop(out);out+=1
def pack(out,work,pool,pool2,tell):
    pics=json.load(open(work+'/pieces.json'));names=[n for n,p in pics.items() if p.get('parts') and n not in KEEP]
    sheets=[];rects=[];report={};count=0;tmp=work+'/textures'
    def source():
        for i,r in enumerate(flow(pool,sheet,names,8)):tell(i,len(names));yield r
    with open(tmp,'wb') as f:
        for b in flow(pool2,compress,pages(source(),sheets,rects,report),6):
            if len(b)!=ONE:raise OSError('A texture has the wrong size.')
            f.write(b);count+=1
    bad=[n for n,r in report.items() if r[1]>6]
    if len(bad)>20:raise ValueError('The enlarged pictures do not match the originals. Please update the driver of the graphics card and try again.')
    body=b''.join(struct.pack('<QHHII4x',*s) for s in sheets)+b''.join(struct.pack('<8H',*r) for r in rects)
    begin=(32+len(body)+4095)//4096*4096
    with open(work+'/whole','wb') as f:
        f.write((struct.pack('<8s5I4x',b'JEKHD001',len(sheets),len(rects),count,PAGE,begin)+body).ljust(begin,b'\0'))
        with open(tmp,'rb') as g:shutil.copyfileobj(g,f,1<<24)
    os.replace(work+'/whole',out);return report
def usable(f):
    """Is this a whole artwork file?"""
    try:
        with open(f,'rb') as g:h=struct.unpack('<8s5I4x',g.read(32))
        return h[0]==b'JEKHD001' and h[4]==PAGE and os.path.getsize(f)==h[5]+h[3]*ONE
    except (OSError,struct.error):return False
def copy(source,folder,progress=lambda text,done,total:None,stopped=lambda:False):
    """Puts artwork that was made on another PC into folder."""
    source=Path(source)
    if source.is_dir():source=source/NAME
    if not usable(source):raise ValueError(f'{source} is not a finished artwork file. Setup on a PC makes it, with the name {NAME}.')
    folder=Path(folder);folder.mkdir(parents=True,exist_ok=True);out=folder/NAME;part=folder/(NAME+'.part');size=source.stat().st_size
    if out.exists() and out.samefile(source):return out
    if shutil.disk_usage(folder).free<size+(1<<28):raise ValueError(f'There is not enough room in {folder}: the artwork takes 2.2 GB.')
    try:
        with open(source,'rb') as f,open(part,'wb') as g:
            while b:=f.read(1<<24):
                if stopped():raise Stopped()
                g.write(b);progress('Copying the artwork',g.tell(),size)
        if not usable(part):raise OSError('The artwork was not copied completely.')
        os.replace(part,out)
    finally:part.unlink(missing_ok=True)
    return out
def make(game,folder,progress=lambda text,done,total:None,stopped=lambda:False,ai=None,keep=False):
    """Makes FOLDER/enhanced-art.pak; returns its path."""
    game=str(game);folder=Path(folder);folder.mkdir(parents=True,exist_ok=True);out=folder/NAME;work=str(folder/'work')
    ai=find_ai(ai);h=hashlib.sha256()
    with open(game,'rb') as f:
        while c:=f.read(1<<20):h.update(c)
    mark=folder/'work/game.txt'
    if os.path.isdir(work) and not(mark.exists() and mark.read_text()==h.hexdigest()):shutil.rmtree(work) # of another game file
    have=sum(f.stat().st_size for f in Path(work).rglob('*') if f.is_file()) if os.path.isdir(work) else 0
    if shutil.disk_usage(folder).free+have<NEED:raise ValueError(f'There is not enough room in {folder}. About {NEED>>30} GB must be free while the artwork is made; the result takes 2.2 GB. Please choose another folder.')
    os.makedirs(work,exist_ok=True);mark.write_text(h.hexdigest())
    def step(text,a,b):
        def tell(i,n):
            if stopped():raise Stopped()
            progress(text,int(1000*(a+(b-a)*i/max(n,1))),1000)
        return tell
    n=max(2,min(3,(os.cpu_count() or 4)//2))
    if not os.path.exists(work+'/pieces.json'):
        with Pool(n,start,(game,work)) as pool:prepare(game,work,pool,step('Step 1 of 3: preparing the pictures',0,.02))
    enlarge_pages(ai,work,step('Step 2 of 3: enlarging with AI (the longest part)',.02,.78),stopped)
    with Pool(n,start,(game,work)) as pool,Pool(n) as pool2:report=pack(str(out),work,pool,pool2,step('Step 3 of 3: putting the artwork together',.78,1))
    if keep:json.dump(report,open(folder/'report.json','w'))
    else:shutil.rmtree(work,ignore_errors=True)
    return out
def main():
    p=argparse.ArgumentParser(description=__doc__);p.add_argument('game');p.add_argument('folder');p.add_argument('--ai');p.add_argument('--keep',action='store_true',help='keep the files in between')
    a=p.parse_args();last=[None]
    def show(text,i,n):
        if (text,i)!=last[0]:last[0]=(text,i);print(f'{i*100/n:5.1f}%  {text}',flush=True)
    try:print(make(a.game,a.folder,show,ai=a.ai,keep=a.keep))
    except ValueError as e:sys.exit(f'Failed: {e}')
if __name__=='__main__':freeze_support();main()
