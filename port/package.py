#!/usr/bin/env python3
"""Put the PS5 install package together: OUTPUT_DIR/PPSA99879-VERSION.zip, from nothing but what build-java.sh and
build-ps5.sh made and the Java and graphics folders named in ../config.sh. The game's own files are never included.
usage: package.py OUTPUT_DIR (settings of ../config.sh in the environment)"""
import hashlib,json,os,pathlib,shutil,subprocess,sys,tempfile,zipfile
S=pathlib.Path(__file__).resolve().parent;R=S.parent;out=pathlib.Path(sys.argv[1]).resolve();out.mkdir(parents=True,exist_ok=True)
work,G=pathlib.Path(os.environ['PS5_WORK']),pathlib.Path(os.environ['PS5_GRAPHICS'])
D=work/'ps5-java25-homebrew/Development';J=D/'.tools/java17/openjdk';image=D/'build/java-lts/17/boot-image';libs=J/'build/ps5-bootstrap/support/modules_libs/java.base'
param=json.loads((S/'param.json').read_text());title,version=param['titleId'],param['contentVersion'];number=version.split('.')[-1]
target=out/f'{title}-{version}.zip'
if target.exists():sys.exit(f'{target} exists; raise the version first')
sha=lambda b:hashlib.sha256(b).hexdigest()
files={}
def add(to,source):
    assert to not in files,to
    files[to]=source if isinstance(source,bytes) else pathlib.Path(source).read_bytes()
def tree(to,folder,suffix=None):
    n=0
    for f in sorted(pathlib.Path(folder).rglob('*')):
        if f.is_file() and '__pycache__' not in f.parts and(suffix is None or f.suffix in suffix):add(f'{to}/{f.relative_to(folder)}',f);n+=1
    assert n,folder
add('eboot.bin',S/'ps5-build/eboot.bin')
add('sce_module/libc.prx',D/'build/native/libc.prx')
add('sce_sys/param.json',S/'param.json')
if not(S/'art/pic0.dds').exists():subprocess.run([sys.executable,'-B',str(S/'art/make-art.py')],check=True)
for a,b in(('icon0.png','icon0.png'),('pic0.dds','pic0.dds'),('pic1.dds','pic1.dds')):add('sce_sys/'+b,S/'art'/a)
A='assets/java17'
tree(A,image);tree(A+'/lib',libs,{'.so'});files.pop(A+'/lib/server/libjsig.so',None);tree(A+'/legal/java.base',J/'src/java.base/share/legal')
add(A+'/classes/HelloLts.class',S/'classes/HelloLts.class')
add(A+f'/extra/jek-game-boot-{number}.jar',S/f'jek-game-boot-{number}.jar')
with tempfile.TemporaryDirectory() as t:
    z=pathlib.Path(t)/'s.zip';subprocess.run([sys.executable,'-B',str(S/'art/start-screens.py'),str(z)],check=True);add(A+'/extra/start-screens.zip',z)
add(A+'/runtime-provenance.json',(json.dumps({'major':17,'upstream':json.loads((D/'java25/lts/upstream.json').read_text())['runtimes']['17'],'build':version},indent=2)+'\n').encode())
# source of everything that is GPL and built here: this repository as committed or changed, and the Java port
for n in subprocess.check_output(['git','-C',str(R),'ls-files','-z','--cached','--others','--exclude-standard'],text=True).split('\0'):
    if n and(R/n).is_file():add(A+'/port-source/repository/'+n,R/n)
tree(A+'/port-source/java25/lts',D/'java25/lts');tree(A+'/port-source/tools',D/'tools',{'.py'})
for n in('emutls_alloc.cpp','emutls_keys.hpp'):add(A+'/port-source/java25/probe/'+n,D/'java25/probe'/n)
box=work/'third_party/libgdx-1.9.12/extensions/gdx-box2d/gdx-box2d/jni';tree(A+'/port-source/box2d-jni',box,{'.cpp','.h'})
for n in('LICENSE','ADDITIONAL_LICENSE_INFO','ASSEMBLY_EXCEPTION'):add('licenses/'+n,J/n)
add('licenses/GPL-3.0.txt',R/'licenses/GPL-3.0.txt');add('licenses/THIRD_PARTY_NOTICES.md',D/'THIRD_PARTY_NOTICES.md');add('licenses/Inter-OFL.txt',D/'assets/fonts/OFL.txt')
add('licenses/NOTICES.md',R/'licenses/NOTICES.md');add('licenses/Cinzel-OFL.txt',S/'art/Cinzel-OFL.txt')
for n in('libgdx-LICENSE.txt','zlib-LICENSE.txt'):add('licenses/'+n,R/'licenses'/n)
tree('licenses/psg',G/'licences')
# checks
e=files['eboot.bin'];assert version.encode() in e and f'jek-game-boot-{number}'.encode() in e,'eboot.bin is of another version; run build-ps5.sh'
assert sha(files['sce_module/libc.prx']).startswith('e6ff45d1')
bad=[n for n in files if n.lower().endswith(('.exe','.sav','.pak','.npy')) or n.rsplit('/',1)[-1]=='config.sh'];assert not bad,bad
import io
own=[n.removeprefix('gog/') for n in zipfile.ZipFile(io.BytesIO(files[A+f'/extra/jek-game-boot-{number}.jar'])).namelist() if not n.endswith('/')];assert own.count('OriginalGameBootHost.class')==2
bad=[n for n in own if (n.startswith('net/') or n.startswith('com/') and n!='com/badlogic/gdx/graphics/g2d/JekSprites.class')];assert not bad,bad
home=str(pathlib.Path.home()).encode();print('files naming the home folder:',[n for n,b in files.items() if home in b] or 'none')
with zipfile.ZipFile(target,'w',zipfile.ZIP_DEFLATED) as z:
    for n in sorted(files):
        i=zipfile.ZipInfo(f'{title}/{n}',(2026,1,1,0,0,0));i.external_attr=0o100777<<16;i.compress_type=zipfile.ZIP_DEFLATED;z.writestr(i,files[n])
assert zipfile.ZipFile(target).testzip() is None
print(target,len(files),'files',target.stat().st_size,'bytes',sha(target.read_bytes()))
