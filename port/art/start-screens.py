#!/usr/bin/env python3
"""Draws the messages of start_screen.hpp. usage: start-screens.py OUTPUT.zip [PREVIEW_DIR]"""
import sys,zipfile,pathlib
import numpy as np
from PIL import Image,ImageDraw,ImageFont
H=pathlib.Path(__file__).parent;sys.path.insert(0,str(H))
import lettering as make
from plate import own_plate
W,T=1920,1080;TEXT='/usr/share/fonts/truetype/liberation/LiberationSans-%s.ttf'
f=lambda size,b='Regular':ImageFont.truetype(TEXT%b,size)
PATH='/data/ek-java/exiledkingdoms.exe'
S={'missing':('Your copy of the game is needed',['This port contains no game files. It plays your own copy of Exiled Kingdoms,','the Windows version from Steam.'],
   ['Easiest: run the Setup program for PC. It finds the game and sends it here.','By hand: in the game\'s Steam folder, take the file exiledkingdoms.exe','and copy it over FTP to the place below.']),
 'partial':('The game file is not complete',['If it is still being copied, just wait.'],
   ['If nothing is being copied, the copy was interrupted or the file is damaged.','Copy it again, with the Setup program for PC or over FTP, to the place below.']),
 'other':('This is a different version of the game',['This port works only with version 1.3.1210, the Windows version from Steam.'],
   ['Let Steam update the game, or use "Verify integrity of game files" in Steam.','Then send it again, with the Setup program for PC or over FTP, to the place below.'])}
def draw(head,intro,steps):
    im=Image.fromarray(np.uint8(np.clip(own_plate(W,T),0,255)));im=make.title(im,W//2,190,92,False);d=ImageDraw.Draw(im)
    y=415;d.text((W/2,y),head,font=f(58,'Bold'),fill=(255,255,255),anchor='mm');y+=82
    for l in intro:d.text((W/2,y),l,font=f(37),fill=(214,220,232),anchor='mm');y+=50
    y+=28
    for l in steps:d.text((W/2,y),l,font=f(37),fill=(214,220,232),anchor='mm');y+=50
    y+=22;b=f(42,'Bold');w=d.textlength(PATH,font=b);d.rounded_rectangle([W/2-w/2-34,y-10,W/2+w/2+34,y+66],14,fill=(12,13,22),outline=(232,130,90),width=3);d.text((W/2,y+28),PATH,font=b,fill=(255,196,140),anchor='mm')
    d.text((W/2,950),'The game starts by itself as soon as the file is here.  To leave, press the PS button and close the game.',font=f(30),fill=(170,178,196),anchor='mm')
    d.text((W/2,996),'An unofficial port, not made or supported by the makers of Exiled Kingdoms.',font=f(26),fill=(140,148,168),anchor='mm')
    return im
with zipfile.ZipFile(sys.argv[1],'w',zipfile.ZIP_DEFLATED,compresslevel=9) as z:
    for n,t in S.items():
        im=draw(*t)
        if len(sys.argv)>2:im.save(pathlib.Path(sys.argv[2])/f'start-{n}.png')
        i=zipfile.ZipInfo(n+'.rgba',(2026,12,29,12,0,0));i.compress_type=zipfile.ZIP_DEFLATED
        z.writestr(i,np.asarray(im.convert('RGBA'))[::-1].tobytes())
