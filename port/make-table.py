"""Add libGDX's native part and the port's own (with Box2D) to the table in which Java looks up native methods.
usage: make-table.py BASE_TABLE.cpp GDX_OBJECT BUILD_DIR LLVM_NM; writes BUILD_DIR/builtin-libraries.cpp"""
import subprocess,sys,pathlib
src,gdx,build,nm=sys.argv[1:];build=pathlib.Path(build);s=open(src).read()
def methods(*objects):
    names=set()
    for o in objects:
        for l in subprocess.check_output([nm,'--defined-only','--extern-only',str(o)],text=True).splitlines():
            f=l.split()
            if len(f)==3 and f[1]=='T' and f[2].startswith('Java_'):names.add(f[2])
    assert names,objects
    return sorted(names)
groups={'gdx64':methods(gdx),'jekglbridge':methods(build/'dispatch-ps5.o',build/'box2d-ps5.o')}
for need in('Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_load','Java_com_badlogic_gdx_utils_BufferUtils_newDisposableByteBuffer'):assert need in groups['gdx64'],need
for need in('Java_GdxGlDispatch_nActive','Java_com_badlogic_gdx_physics_box2d_World_newWorld'):assert need in groups['jekglbridge'],need
head='static const Library libraries[]={';assert s.count(head)==1
a=s.index(head);b=s.index('};',a);code=rows=''
for lib,names in groups.items():
    assert 'symbols_'+lib not in s
    code+=''.join(f'extern "C" void {lib}_symbol_{i}() __asm__("{n}");\n' for i,n in enumerate(names))
    code+=f'extern "C" int lts_builtin_load_{lib}(void*,void*){{return 0x00010008;}}\nstatic const Symbol symbols_{lib}[]={{'
    code+=''.join(f'{{"{n}", reinterpret_cast<void *>(&{lib}_symbol_{i})}},\n' for i,n in enumerate(names))
    code+=f'{{"JNI_OnLoad_{lib}",reinterpret_cast<void*>(&lts_builtin_load_{lib})}}}};\n'
    rows+=f',\n{{"lib{lib}.so",symbols_{lib},sizeof(symbols_{lib})/sizeof(Symbol)}}'
(build/'builtin-libraries.cpp').write_text(s[:a]+code+s[a:b]+rows+s[b:])
print('table entries',{k:len(v) for k,v in groups.items()})
