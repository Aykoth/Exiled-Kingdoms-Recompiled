"""Cuts the player's own game pictures into pieces, packs them on pages for the enlarger. The game file is only read.
usage: prepare.py GAME.exe OUT"""
import zipfile,io,json,os,sys,hashlib
import numpy as np
from PIL import Image
from multiprocessing import Pool
Image.MAX_IMAGE_PIXELS=None
PAD=12;PAGE=2048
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
G,O=(sys.argv+['',''])[1:3]
if __name__=='__main__':
    names=[n for n in zipfile.ZipFile(G).namelist() if n.startswith('data/') and n.lower().endswith('.png') and '/fonts/' not in n and '/icon_' not in n and 'mouse' not in n]
    names.sort(key=lambda n:(rank(n),n));os.makedirs(O+'/in',exist_ok=True)
    same={};pics={};page=None;no=-1;x=y=row=0;area=0
    def flush():
        if page is not None:Image.fromarray(page[:y+row]).save(f'{O}/in/{no:04d}.png',compress_level=1)
    with Pool(4) as pool:
        for n,size,key,P in pool.imap(one,names,chunksize=1):
            if key is None:continue
            if key in same:pics[n]={'same':same[key]};continue
            same[key]=n;L=[]
            for box,im in sorted(P,key=lambda p:-p[1].shape[0]):
                h,w=im.shape[:2];area+=h*w
                if w>PAGE or h>PAGE:
                    flush();no+=1;page=im;x=0;y=0;row=h;L.append((*box,no,PAD,PAD));flush();page=None;continue
                if page is not None and x+w>PAGE:x=0;y+=row;row=0
                if page is None or y+h>PAGE:
                    flush();no+=1;page=np.zeros((PAGE,PAGE,3),np.uint8);x=y=row=0
                page[y:y+h,x:x+w]=im;L.append((*box,no,x+PAD,y+PAD));x+=w;row=max(row,h)
            pics[n]={'size':size,'parts':L}
    flush();json.dump(pics,open(O+'/pieces.json','w'))
    print(len(names),'pictures',len(pics),'kept',sum('same' in p for p in pics.values()),'same',sum(len(p.get('parts',())) for p in pics.values()),'pieces',no+1,'pages',area/1e6,'MP')
