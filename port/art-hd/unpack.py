"""Unpacked local copies of the enlarged pages, so pack.py can read parts of them quickly. usage: unpack.py WORK PAGES"""
import sys,os,numpy as np
from PIL import Image
from multiprocessing import Pool
Image.MAX_IMAGE_PIXELS=None
def f(n):np.save(sys.argv[2]+'/'+n[:4]+'.npy',np.asarray(Image.open(sys.argv[1]+'/out/'+n).convert('RGB')))
if __name__=='__main__':
    os.makedirs(sys.argv[2],exist_ok=True)
    with Pool(4) as p:p.map(f,sorted(os.listdir(sys.argv[1]+'/out')),chunksize=1)
