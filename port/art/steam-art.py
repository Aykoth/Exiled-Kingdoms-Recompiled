#!/usr/bin/env python3
"""Pictures for a Steam library entry, from background.png and the port's sign. usage: steam-art.py OUTPUT_DIR"""
import sys,pathlib
import numpy as np
from PIL import Image
H=pathlib.Path(__file__).parent;sys.path.insert(0,str(H))
import lettering
from plate import own_plate
O=pathlib.Path(sys.argv[1]);O.mkdir(parents=True,exist_ok=True);bg=Image.open(H/'background.png').convert('RGB')
def sign(w,h,size,base):return lettering.title(Image.fromarray(np.uint8(np.clip(own_plate(w,h),0,255))),w//2,base,size,True)
s=sign(1800,732,232,266)
s.resize((900,366),Image.LANCZOS).save(O/'logo.png')
bg.crop((0,60,3840,1300)).resize((1920,620),Image.LANCZOS).save(O/'hero.png')          # above the sign of the picture
c=Image.new('RGB',(1200,1800));c.paste(bg.crop((1900,20,3840,2160)).resize((1200,1324),Image.LANCZOS),(0,0));c.paste(s.resize((1200,488),Image.LANCZOS),(0,1312));c.resize((600,900),Image.LANCZOS).save(O/'cover.png')
w=bg.copy();w.paste(bg.crop((90,2064,1890,2104)),(90,1786));w.paste(s.resize((1770,720),Image.LANCZOS),(105,1070))  # the sign higher up, grass where the old one showed
w.crop((0,20,3840,1815)).resize((920,430),Image.LANCZOS).save(O/'wide.png')
