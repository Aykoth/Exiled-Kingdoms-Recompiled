"""Puts the enlarged pages back together, checks them against the originals and writes enhanced-art.pak (see hd.inc).
usage: pack.py GAME.exe WORK OUT.pak [filter]"""
import zipfile,io,json,os,sys,struct,ctypes
sys.path.insert(0,os.path.dirname(os.path.abspath(__file__)))
import numpy as np
from PIL import Image
from multiprocessing import Pool
from prepare import bleed
Image.MAX_IMAGE_PIXELS=None
S=4;PAD=12;PAGE=2048;GUT=4;MAX=250
G,WORK,OUT=sys.argv[1:4];ONLY=sys.argv[4] if len(sys.argv)>4 else ''
KEEP={'data/ui/uiskin.png','data/graphics/portraits/female/60.png','data/graphics/portraits/female/21.png'} # small frames and letters, which must stay exact
pics=json.load(open(WORK+'/pieces.json'))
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
_page={}
def page(i):
    if i not in _page:
        f=f'{os.path.dirname(os.path.abspath(OUT))}/pages/{i:04d}.npy' # unpacked copies, made once; reading parts of them is quick
        _page[i]=np.load(f,mmap_mode='r') if os.path.exists(f) else np.asarray(Image.open(f'{WORK}/out/{i:04d}.png').convert('RGB'))
        if len(_page)>50:_page.pop(next(iter(_page)))
    return _page[i]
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
                if t[d1<.9].min()>.98 and t[d1>1.12].max()<.1:soft[y*S:y*S+32*S,x*S:x*S+64*S]=cover;whole[n]=whole.get(n,0)+1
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
def compress(job):
    i,b=job;L=ctypes.CDLL(os.path.join(os.path.dirname(os.path.abspath(__file__)),'bc7.so'));out=[]
    a=np.frombuffer(b,np.uint8).reshape(PAGE,PAGE,4)
    for level in range(3):
        o=np.zeros(a.shape[0]*a.shape[1],np.uint8);L.encode(np.ascontiguousarray(a).ctypes.data_as(ctypes.c_void_p),a.shape[1],a.shape[0],o.ctypes.data_as(ctypes.c_void_p));out.append(o.tobytes())
        f=a.astype(np.float32);A=f[...,3:]+.01;H=a.shape[0]//2;c=(f[...,:3]*A).reshape(H,2,H,2,3).sum((1,3))/A.reshape(H,2,H,2,1).sum((1,3))
        a=np.uint8(np.dstack([c,f[...,3].reshape(H,2,H,2).mean((1,3))])+.5)
    return i,b''.join(out)
FLAT=flat_tiles();whole={};ONE=PAGE*PAGE*21//16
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
        while out in ready:yield out,ready.pop(out);out+=1
    for q in open_:ready[q.no]=q.a.tobytes()
    while out in ready:yield out,ready.pop(out);out+=1
if __name__=='__main__':
    names=[n for n,p in pics.items() if 'parts' in p and p['parts'] and ONLY in n and n not in KEEP and all(os.path.exists(f"{WORK}/out/{r[4]:04d}.png") for r in p['parts'])]
    sheets=[];rects=[];report={};tmp=OUT+'.pages';count=0
    with Pool(3) as A,Pool(3) as B,open(tmp,'wb') as f:
        for i,b in B.imap(compress,pages(A.imap(sheet,names),sheets,rects,report)):
            assert i==count and len(b)==ONE;f.write(b);count+=1
    head=struct.pack('<8s5I',b'JEKHD001',len(sheets),len(rects),count,PAGE,0)
    body=b''.join(struct.pack('<QHHII4x',*s) for s in sheets)+b''.join(struct.pack('<8H',*r) for r in rects)
    start=(len(head)+4+len(body)+4095)//4096*4096
    head=struct.pack('<8s5I4x',b'JEKHD001',len(sheets),len(rects),count,PAGE,start)
    with open(OUT,'wb') as f:
        f.write((head+body).ljust(start,b'\0'))
        with open(tmp,'rb') as g:
            while b:=g.read(1<<24):f.write(b)
    os.remove(tmp);json.dump(report,open(OUT+'.json','w'))
    print(len(sheets),'sheets',len(rects),'rects',count,'pages',os.path.getsize(OUT)>>20,'MiB')
