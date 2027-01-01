#!/usr/bin/env python3
"""Make everything build-ps5.sh links besides the port itself: the console's Java as linkable objects, the
application heap, libGDX's picture code, zlib and the start code. Usage: prepare-ps5.py OUTPUT_DIR
Reads the settings of ../config.sh from the environment. See docs/BUILD.md for what has to be there first."""
import json,os,pathlib,re,shutil,subprocess,sys
here=pathlib.Path(__file__).resolve().parent
def need(n):
    v=os.environ.get(n)
    if not v or not pathlib.Path(v).exists():sys.exit(f'{n} is not set or does not exist; see config.example.sh')
    return pathlib.Path(v).resolve()
work,llvm,zsrc=need('PS5_WORK'),need('LLVM_HOME'),need('ZLIB_SOURCE')
java=work/'ps5-java25-homebrew/Development';gdx=work/'third_party/libgdx-1.9.12/gdx/jni'
sdk=java/'.tools/native-sdk/ps5-payload-sdk';native=java/'.tools/native-app/tooling/native'
hotspot=java/'.tools/java17/openjdk';headers=hotspot/'build/ps5-bootstrap/support/modules_include/java.base'
for f in(sdk,native,hotspot/'build/ps5-bootstrap/hotspot/variant-server/libjvm/objs',gdx):
    if not f.exists():sys.exit(f'missing {f}; see docs/BUILD.md')
out=pathlib.Path(sys.argv[1]).resolve();out.mkdir(parents=True,exist_ok=True)
L=llvm/'bin'
def run(*a):subprocess.run([str(x) for x in a],check=True)
target=['-target','x86_64-sie-ps5','-fvisibility-nodllstorageclass=default','-isysroot',sdk]
cinc=['-isystem',sdk/'target/include'];cxxinc=['-isystem',sdk/'target/include/c++/v1',*cinc]
names=[f'-ffile-prefix-map={work}=.',f'-ffile-prefix-map={here}=port'] # no folder names of this PC in the program
base=[*names,'-O2','-fno-stack-protector','-fno-plt','-femulated-tls','-ffunction-sections','-fdata-sections']
os.environ['LLVM_CONFIG']=str(L/'llvm-config')

# start code of ps5-native-app-boilerplate
for name in('crt','cpp_runtime'):
    run(L/'clang++',*target,*cxxinc,*base,'-std=c++20','-Wall','-Wextra','-Werror','-fno-exceptions','-fno-rtti','-c',native/f'app_{name}.cpp','-o',out/f'{name}.o')
# application heap of ps5-opengl, 512 MB
for name in('jek058_heap','heap_size'):
    run(L/'clang',*target,*cinc,*base,'-std=c11','-Wall','-Wextra','-c',here/'native-heap'/f'{name}.c','-o',out/f'{name}.o')
# libGDX's own native part, with this port's picture reader
image=here/'native-image';flags=[*names,'-O2','-fPIC','-ffunction-sections','-fdata-sections','-w','-I',headers,'-I',headers/'freebsd','-I',image,'-I',gdx,'-I',gdx/'etc1'];objs=[]
for f in(image/'com.badlogic.gdx.graphics.g2d.Gdx2DPixmap.cpp',gdx/'com.badlogic.gdx.graphics.glutils.ETC1.cpp',gdx/'com.badlogic.gdx.math.Matrix4.cpp',gdx/'com.badlogic.gdx.utils.BufferUtils.cpp',gdx/'etc1/etc1_utils.cpp'):
    o=out/(f.name+'.o');run(sdk/'bin/prospero-clang++','-std=c++17',*flags,'-c',f,'-o',o);objs.append(o)
o=out/'gdx2d.c.o';run(sdk/'bin/prospero-clang','-std=c11',*flags,'-DNOJNI','-c',image/'gdx2d.c','-o',o);objs.append(o)
run(L/'ld.lld','-r','-o',out/'libgdx2d-ps5.o',*objs)
# zlib and minizip
def archive(name,files,extra=()):
    d=out/name;d.mkdir(exist_ok=True);made=[]
    for f in files:
        o=d/(f.stem+'.o');run(L/'clang',*target,*cinc,*base,'-std=c11','-w','-DHAVE_UNISTD_H',*extra,'-I',zsrc,'-c',f,'-o',o);made.append(o)
    a=out/f'lib{name}.a';a.unlink(missing_ok=True);run(L/'llvm-ar','rcs',a,*made)
archive('z',sorted(zsrc.glob('*.c')))
mz=zsrc/'contrib/minizip';archive('minizip',[mz/'ioapi.c',mz/'unzip.c'],['-DUSE_FILE32API'])
(out/'include').mkdir(exist_ok=True);shutil.copytree(mz,out/'include/minizip',dirs_exist_ok=True,ignore=lambda d,n:[x for x in n if not x.endswith('.h')])
# Java: the real HotSpot and core libraries as single objects
run(sys.executable,java/'tools/java_lts_resident.py','--llvm-home',llvm,'--lld',L/'ld.lld','--output-dir',out/'resident')
# C library without the payload's memory calls, and thread-local storage usable before Java starts
libc=out/'native-libc.a';shutil.copy2(sdk/'target/lib/libc.a',libc);run(L/'llvm-ar','d',libc,'mman.o')
sys.path.insert(0,str(java/'tools'))
from java_compiler_tls import stage_compiler_tls
backend=stage_compiler_tls(java,out,L,sdk,libc,hotspot/'src/hotspot/share',java17=True)
# memory layout of the program
s=(native/'ps5-pie.ld').read_text()
def put(anchor,new):
    global s
    if s.count(anchor)!=1:sys.exit('the linker script changed: '+anchor)
    s=s.replace(anchor,new)
for sec,label in(('.eh_frame_hdr','__eh_frame_hdr'),('.eh_frame','__eh_frame')):
    a=f'KEEP(*({sec}))';put(a,f'PROVIDE_HIDDEN({label}_start = .); {a} PROVIDE_HIDDEN({label}_end = .);')
a='        *(.text .text.*)';put(a,f'        PROVIDE_HIDDEN(__lts_jvm_text_start = .);\n        *(.text.lts_jvm*)\n        PROVIDE_HIDDEN(__lts_jvm_text_end = .);\n{a}')
a='        *(.data.rel.ro .data.rel.ro.*)';put(a,f'        PROVIDE_HIDDEN(__jvm_init_array_start = .);\n        KEEP(*(SORT_BY_INIT_PRIORITY(.data.rel.ro.jvm_init_array.*)))\n        KEEP(*(.data.rel.ro.jvm_init_array))\n        PROVIDE_HIDDEN(__jvm_init_array_end = .);\n{a}')
(out/'layout.ld').write_text(s)
print('ready:',out)
