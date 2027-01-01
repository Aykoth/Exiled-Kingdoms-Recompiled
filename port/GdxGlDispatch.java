// SPDX-License-Identifier: Apache-2.0
import com.badlogic.gdx.graphics.GL30;
import com.badlogic.gdx.graphics.GL20;
import java.lang.reflect.*;
import java.nio.*;
import java.util.*;

/** Narrow core-profile GL30 adapter; unsupported calls fail explicitly. */
public final class GdxGlDispatch {
    private boolean traceCreate;
    private int glTraceCount=0,textureTraceCount=0;
    private long textureBytes=0;
    public void traceCreate(boolean enabled){traceCreate=enabled;}
    private final Thread owner=Thread.currentThread();
    private final Set<String> calls=new HashSet<>();
    private final GL30 gl=new JekGl(this);
    public GL30 gl(){return gl;}
    public SortedSet<String> calls(){return new TreeSet<>(calls);}
    private static int i(Object[] a,int n){return (Integer)a[n];}
    private static boolean b(Object[] a,int n){return (Boolean)a[n];}
    private static int width(Buffer p){
        if(p instanceof ByteBuffer)return 1;
        if(p instanceof ShortBuffer||p instanceof CharBuffer)return 2;
        if(p instanceof IntBuffer||p instanceof FloatBuffer)return 4;
        if(p instanceof LongBuffer||p instanceof DoubleBuffer)return 8;
        throw new IllegalArgumentException("Unknown buffer kind "+p.getClass());
    }
    private static int offset(Buffer p,int bytes,boolean nullable,boolean output){
        if(bytes<0)throw new IllegalArgumentException("Negative buffer extent");
        if(p==null){if(nullable)return 0;throw new IllegalArgumentException("Null GL buffer");}
        if(!p.isDirect()||(output&&p.isReadOnly())||(long)p.remaining()*width(p)<bytes)
            throw new IllegalArgumentException("GL requires direct buffer with sufficient "+(output?"writable ":"")+"remaining bytes");
        return Math.multiplyExact(p.position(),width(p));
    }
    private static void put(IntBuffer p,int value){if(p==null||p.remaining()<1||p.isReadOnly())throw new IllegalArgumentException("Output buffer");p.put(p.position(),value);}
    private int unpackAlignment=4,packAlignment=4;
    private static int pixelBytes(int w,int h,int format,int type,int alignment){
        if(w<0||h<0)throw new IllegalArgumentException("negative pixel dimensions");
        int bpp;
        if(type==GL20.GL_UNSIGNED_BYTE && (format==GL20.GL_RGBA||format==GL20.GL_RGB)) bpp=format==GL20.GL_RGBA?4:3;
        else if(type==GL20.GL_UNSIGNED_BYTE&&(format==0x1906||format==0x190a)) bpp=format==0x1906?1:2;
        else if(type==GL20.GL_UNSIGNED_SHORT_5_6_5 && format==GL20.GL_RGB) bpp=2;
        else if((type==GL20.GL_UNSIGNED_SHORT_4_4_4_4||type==GL20.GL_UNSIGNED_SHORT_5_5_5_1)&&format==GL20.GL_RGBA)bpp=2;
        else throw new UnsupportedOperationException(String.format("Unsupported pixel format/type 0x%x/0x%x",format,type));
        if(w==0||h==0)return 0;
        int row=Math.multiplyExact(w,bpp);
        int stride=Math.multiplyExact(Math.addExact(row,alignment-1)/alignment,alignment);
        return Math.addExact(Math.multiplyExact(h-1,stride),row);
    }
    Object invoke(String name,Object... args){
        boolean trace=traceCreate && glTraceCount<48;
        if(trace){glTraceCount++;HelloLts.mark(32,"GL ENTER "+name);}
        try{
            Object result=dispatch(name,args);
            if(trace)HelloLts.mark(32,"GL RETURN "+name);
            return result;
        }
        catch(RuntimeException|Error failure){HelloLts.mark(98,"GL unsupported/failure "+name+": "+failure);throw failure;}
    }
    // The core profile has no default vertex array, so object zero maps to one of ours.
    private final int fallbackVao,streamIndices;
    private final int[] streamVertices=new int[16];
    /** Everything made on the graphics card: textures, buffers, vertex arrays, programs, shaders, and what the simple calls make. */
    private final List<BitSet> made=List.of(new BitSet(),new BitSet(),new BitSet(),new BitSet(),new BitSet(),new BitSet(),new BitSet());
    private int gen(int kind){int id=nGen(kind);made.get(kind).set(id);return id;}
    private void delete(int kind,int id){made.get(kind).clear(id);nDelete(kind,id);}
    private int keep(int kind,int id){made.get(kind).set(id);return id;}
    /** Before the other game starts: what this one left behind is given back. */
    void release(){
        int n=0;for(BitSet b:made)n+=b.cardinality();
        nglUseProgram(0);ints(SIMPLE.get("glBindFramebuffer"),0x8D40,0);
        for(int kind=0;kind<3;kind++)for(int id:made.get(kind).stream().toArray())nDelete(kind,id);
        made.get(3).stream().forEach(GdxGlDispatch::nglDeleteProgram);made.get(4).stream().forEach(GdxGlDispatch::nglDeleteShader);
        made.get(5).stream().forEach(id->ints(SIMPLE.get("glDeleteFramebuffer"),id));made.get(6).stream().forEach(id->ints(SIMPLE.get("glDeleteRenderbuffer"),id));
        for(BitSet b:made)b.clear();
        OriginalGameBootHost.log("graphics objects given back: "+n);
    }
    GdxGlDispatch(){fallbackVao=gen(2);streamIndices=gen(1);nglBindVertexArray(fallbackVao);}
    void bindVao(int id){nglBindVertexArray(id==0?fallbackVao:id);}
    // Client-side vertex and index arrays (box2dlights) are copied to streaming buffers.
    private void clientVertices(int index,int size,int type,boolean norm,int stride,Buffer p){
        if(!p.isDirect())throw new IllegalArgumentException("vertices must be direct");
        nClientVertices(index,size,type,norm,stride,p,p.position()*width(p),p.limit()*width(p));
    }
    private void clientIndices(int mode,int count,int type,Buffer p){
        int each=type==GL20.GL_UNSIGNED_BYTE?1:type==GL20.GL_UNSIGNED_SHORT?2:4,bytes=Math.multiplyExact(count,each);
        nglBindBuffer(GL20.GL_ELEMENT_ARRAY_BUFFER,streamIndices);
        nBufferData(GL20.GL_ELEMENT_ARRAY_BUFFER,bytes,p,offset(p,bytes,false,false),GL20.GL_STREAM_DRAW);
        nDrawElements(mode,count,type,0);
        nglBindBuffer(GL20.GL_ELEMENT_ARRAY_BUFFER,0);
    }
    private FloatBuffer scratch=ByteBuffer.allocateDirect(4096).order(ByteOrder.nativeOrder()).asFloatBuffer();
    private IntBuffer intScratch=ByteBuffer.allocateDirect(1024).order(ByteOrder.nativeOrder()).asIntBuffer();
    FloatBuffer direct(float[] v,int off,int n){
        Objects.checkFromIndexSize(off,n,v.length);
        if(scratch.capacity()<n)scratch=ByteBuffer.allocateDirect(Math.multiplyExact(n,4)).order(ByteOrder.nativeOrder()).asFloatBuffer();
        scratch.clear();scratch.put(v,off,n).flip();return scratch;
    }
    private IntBuffer direct(int[] v,int off,int n){
        Objects.checkFromIndexSize(off,n,v.length);
        if(intScratch.capacity()<n)intScratch=ByteBuffer.allocateDirect(Math.multiplyExact(n,4)).order(ByteOrder.nativeOrder()).asIntBuffer();
        intScratch.clear();intScratch.put(v,off,n).flip();return intScratch;
    }
    void matrix4(int loc,int count,boolean tr,float[] v,int off){int n=Math.multiplyExact(count,16);nMatrix4(loc,count,tr,direct(v,off,n),0);}
    private void uniformv(int kind,int comps,int loc,int count,boolean tr,Object v,int off){
        int n=Math.multiplyExact(count,comps);Buffer p;
        if(v instanceof float[] f)p=direct(f,off,n);else if(v instanceof int[] q)p=direct(q,off,n);else p=(Buffer)v;
        nUniformv(kind,loc,count,tr,p,offset(p,Math.multiplyExact(n,4),false,false));
    }
    void bufferData(int t,int bytes,Buffer p,int usage){nBufferData(t,bytes,p,offset(p,bytes,true,false),usage);}
    void bufferSubData(int t,int at,int bytes,Buffer p){nBufferSubData(t,at,bytes,p,offset(p,bytes,false,false));}
    private int ints(int op,int... v){int[] a=v.length==8?v:Arrays.copyOf(v,8);return nInts(op,a[0],a[1],a[2],a[3],a[4],a[5],a[6],a[7]);}
    private static int[] args(Object[] a){int[] r=new int[a.length];for(int j=0;j<r.length;j++)r[j]=a[j] instanceof Boolean x?(x?1:0):(Integer)a[j];return r;}
    private static final Map<String,Integer> SIMPLE=new HashMap<>();
    static{
        String[] names={"glBindFramebuffer","glBindRenderbuffer","glCheckFramebufferStatus","glFramebufferRenderbuffer","glFramebufferTexture2D","glRenderbufferStorage","glGenerateMipmap","glBlendEquation","glBlendEquationSeparate","glCullFace","glDepthFunc","glFrontFace","glStencilFunc","glStencilMask","glStencilOp","glColorMask","glFlush","glFinish","glUniform2i","glUniform3i","glUniform4i","glDetachShader","glIsEnabled","glIsTexture","glVertexAttribDivisor","glDrawArraysInstanced","glCopyTexImage2D","glCopyTexSubImage2D","glClearStencil","glValidateProgram","glGenFramebuffer","glGenRenderbuffer","glDeleteFramebuffer","glDeleteRenderbuffer"};
        for(int j=0;j<names.length;j++)SIMPLE.put(names[j],j);
    }
    // Legacy Alpha/LuminanceAlpha uploads expand to RGBA in the core profile.
    private ByteBuffer expand(ByteBuffer source,int w,int h,int f,int bytes){
        int base=offset(source,bytes,false,false),channels=f==0x1906?1:2,row=w*channels,stride=(row+unpackAlignment-1)/unpackAlignment*unpackAlignment;
        ByteBuffer dest=ByteBuffer.allocateDirect(Math.multiplyExact(Math.multiplyExact(w,h),4));
        if(w>0&&h>0)nExpand(source,base,stride,channels,w,h,dest); // millions of pixels: too slow in interpreted Java
        return dest;
    }
    private Object dispatch(String n,Object[] a){
        if(Thread.currentThread()!=owner)throw new IllegalStateException("Wrong GL thread");
        calls.add(n);
        Integer simple=SIMPLE.get(n);
        if(simple!=null){
            int r=ints(simple,args(a));
            switch(n){case "glGenFramebuffer"->made.get(5).set(r);case "glGenRenderbuffer"->made.get(6).set(r);case "glDeleteFramebuffer"->made.get(5).clear(i(a,0));case "glDeleteRenderbuffer"->made.get(6).clear(i(a,0));}
            return n.startsWith("glIs")?(Object)(r!=0):(Object)r;
        }
        switch(n){
            case "glCreateShader": return keep(4,nglCreateShader((Integer)a[0]));
            case "glCreateProgram": return keep(3,nglCreateProgram());
            case "glGetError": return nglGetError();
            case "glCompileShader": nglCompileShader((Integer)a[0]); return null;
            case "glAttachShader": nglAttachShader((Integer)a[0], (Integer)a[1]); return null;
            case "glLinkProgram": nglLinkProgram((Integer)a[0]); return null;
            case "glUseProgram": nglUseProgram((Integer)a[0]); return null;
            case "glDeleteShader": made.get(4).clear(i(a,0));nglDeleteShader((Integer)a[0]); return null;
            case "glDeleteProgram": made.get(3).clear(i(a,0));nglDeleteProgram((Integer)a[0]); return null;
            case "glBindBuffer": if(i(a,0)!=GL20.GL_ARRAY_BUFFER&&i(a,0)!=GL20.GL_ELEMENT_ARRAY_BUFFER)throw new UnsupportedOperationException("Only vertex/index buffer targets qualified"); nglBindBuffer(i(a,0),i(a,1)); return null;
            case "glBindTexture": nglBindTexture((Integer)a[0], (Integer)a[1]); return null;
            case "glBindVertexArray": bindVao(i(a,0)); return null;
            case "glEnableVertexAttribArray": nglEnableVertexAttribArray((Integer)a[0]); return null;
            case "glDisableVertexAttribArray": nglDisableVertexAttribArray((Integer)a[0]); return null;
            case "glTexParameteri": nglTexParameteri((Integer)a[0], (Integer)a[1], (Integer)a[2]); return null;
            case "glTexParameterf": nglTexParameterf((Integer)a[0], (Integer)a[1], (Float)a[2]); return null;
            case "glActiveTexture": nglActiveTexture((Integer)a[0]); return null;
            case "glPixelStorei": if((i(a,0)!=GL20.GL_PACK_ALIGNMENT&&i(a,0)!=GL20.GL_UNPACK_ALIGNMENT)||(i(a,1)!=1&&i(a,1)!=2&&i(a,1)!=4))throw new UnsupportedOperationException("Only bounded RGBA pixel alignment qualified"); nglPixelStorei(i(a,0),i(a,1));if(i(a,0)==GL20.GL_UNPACK_ALIGNMENT)unpackAlignment=i(a,1);else packAlignment=i(a,1); return null;
            case "glBlendFunc": nglBlendFunc((Integer)a[0], (Integer)a[1]); return null;
            case "glBlendFuncSeparate": nglBlendFuncSeparate((Integer)a[0], (Integer)a[1], (Integer)a[2], (Integer)a[3]); return null;
            case "glDepthMask": nglDepthMask((Boolean)a[0]); return null;
            case "glEnable": if(i(a,0)!=GL20.GL_TEXTURE_2D)nglEnable((Integer)a[0]); return null;
            case "glDisable": if(i(a,0)!=GL20.GL_TEXTURE_2D)nglDisable((Integer)a[0]); return null;
            case "glClear": nglClear((Integer)a[0]); return null;
            case "glClearColor": nglClearColor((Float)a[0], (Float)a[1], (Float)a[2], (Float)a[3]); return null;
            case "glViewport": nglViewport((Integer)a[0], (Integer)a[1], (Integer)a[2], (Integer)a[3]); return null;
            case "glScissor": nglScissor(i(a,0),i(a,1),i(a,2),i(a,3)); return null;
            case "glUniform1i": nglUniform1i((Integer)a[0], (Integer)a[1]); return null;
            case "glUniform1f": nglUniform1f((Integer)a[0], (Float)a[1]); return null;
            case "glUniform2f": nglUniform2f((Integer)a[0], (Float)a[1], (Float)a[2]); return null;
            case "glUniform3f": nglUniform3f((Integer)a[0], (Float)a[1], (Float)a[2], (Float)a[3]); return null;
            case "glUniform4f": nglUniform4f((Integer)a[0], (Float)a[1], (Float)a[2], (Float)a[3], (Float)a[4]); return null;
            case "glDrawArrays": nglDrawArrays((Integer)a[0], (Integer)a[1], (Integer)a[2]); return null;
            case "glGetString": return nString(i(a,0));
            case "glGenTexture": return gen(0);
            case "glGenBuffer": return gen(1);
            case "glDeleteTexture": delete(0,i(a,0));return null;
            case "glDeleteBuffer": delete(1,i(a,0));return null;
            case "glGenVertexArrays": case "glDeleteVertexArrays": {
                int count=i(a,0); boolean gen=n.startsWith("glGen"); if(count<0)throw new IllegalArgumentException("count");
                if(a.length==2&&a[1] instanceof IntBuffer p){
                    if(p.remaining()<count||(gen&&p.isReadOnly()))throw new IllegalArgumentException("VAO buffer");
                    for(int j=0;j<count;j++)if(gen)p.put(p.position()+j,gen(2));else delete(2,p.get(p.position()+j));
                } else if(a.length==3&&a[1] instanceof int[] p){
                    int off=i(a,2);Objects.checkFromIndexSize(off,count,p.length);
                    for(int j=0;j<count;j++)if(gen)p[off+j]=gen(2);else delete(2,p[off+j]);
                }else throw new UnsupportedOperationException(n);
                return null;
            }
            case "glShaderSource": nSource(i(a,0),JekArtShader.rewrite((String)a[1]));return null;
            case "glGetShaderiv": case "glGetProgramiv": put((IntBuffer)a[2],nObjectParam(n.equals("glGetProgramiv"),i(a,0),i(a,1)));return null;
            case "glGetShaderInfoLog": case "glGetProgramInfoLog": return nInfoLog(n.equals("glGetProgramInfoLog"),i(a,0));
            case "glGetAttribLocation": case "glGetUniformLocation": return nLocation(n.equals("glGetUniformLocation"),i(a,0),(String)a[1]);
            case "glGetActiveAttrib": case "glGetActiveUniform": {
                int[] result=new int[2];String s=nActive(n.equals("glGetActiveUniform"),i(a,0),i(a,1),result);
                put((IntBuffer)a[2],result[0]);put((IntBuffer)a[3],result[1]);return s;
            }
            case "glBufferData": {
                Buffer p=(Buffer)a[2];int bytes=i(a,1);nBufferData(i(a,0),bytes,p,offset(p,bytes,true,false),i(a,3));return null;
            }
            case "glBufferSubData": {
                Buffer p=(Buffer)a[3];int bytes=i(a,2);if(i(a,1)<0)throw new IllegalArgumentException("negative destination offset");
                nBufferSubData(i(a,0),i(a,1),bytes,p,offset(p,bytes,false,false));return null;
            }
            case "glVertexAttribPointer": {
                if(a[5] instanceof Buffer p){clientVertices(i(a,0),i(a,1),i(a,2),b(a,3),i(a,4),p);return null;}
                if(i(a,5)<0)throw new IllegalArgumentException("negative vertex offset");
                nVertexPointer(i(a,0),i(a,1),i(a,2),b(a,3),i(a,4),i(a,5));return null;
            }
            case "glDrawElements": {
                if(a[3] instanceof Buffer p){clientIndices(i(a,0),i(a,1),i(a,2),p);return null;}
                if(i(a,3)<0)throw new IllegalArgumentException("negative index offset");
                nDrawElements(i(a,0),i(a,1),i(a,2),i(a,3));return null;
            }
            case "glTexImage2D": {
                Buffer p=(Buffer)a[8];int w=i(a,3),h=i(a,4),f=i(a,6),t=i(a,7);
                int bytes=pixelBytes(w,h,f,t,unpackAlignment);
                if(traceCreate && textureTraceCount<16){
                    textureTraceCount++;
                    textureBytes+=bytes;
                    HelloLts.mark(33,"TEXTURE upload "+w+"x"+h+" sourceBytes="+bytes+" cumulativeSourceBytes="+textureBytes);
                }
                // Core profile removed legacy Alpha/LuminanceAlpha formats.
                // Expand their channel semantics into RGBA for this upload only.
                if((f==0x1906||f==0x190a)&&t==GL20.GL_UNSIGNED_BYTE){
                    if(p==null){nTexImage(i(a,0),i(a,1),GL20.GL_RGBA,w,h,i(a,5),GL20.GL_RGBA,t,null,0);return null;}
                    if(!(p instanceof ByteBuffer source))throw new IllegalArgumentException("Legacy image requires direct ByteBuffer");
                    int base=offset(source,bytes,false,false);
                    int channels=f==0x1906?1:2,row=Math.multiplyExact(w,channels),stride=Math.multiplyExact(Math.addExact(row,unpackAlignment-1)/unpackAlignment,unpackAlignment);
                    int converted=Math.multiplyExact(Math.multiplyExact(w,h),4);
                    ByteBuffer dest=ByteBuffer.allocateDirect(converted);
                    if(w>0&&h>0)nExpand(source,base,stride,channels,w,h,dest); // in Java this took seconds for the hero's pictures
                    nTexImage(i(a,0),i(a,1),GL20.GL_RGBA,w,h,i(a,5),GL20.GL_RGBA,t,dest,0);return null;
                }
                nTexImage(i(a,0),i(a,1),i(a,2),w,h,i(a,5),f,t,p,offset(p,bytes,true,false));return null;
            }
            case "glReadPixels": {
                Buffer p=(Buffer)a[6];int bytes=pixelBytes(i(a,2),i(a,3),i(a,4),i(a,5),packAlignment);
                nReadPixels(i(a,0),i(a,1),i(a,2),i(a,3),i(a,4),i(a,5),p,offset(p,bytes,false,true));return null;
            }
            case "glUniformMatrix4fv": {
                int count=i(a,1), elements=Math.multiplyExact(count,16);
                if(count<0)throw new IllegalArgumentException("Negative matrix count");
                FloatBuffer p;
                if(a[3] instanceof FloatBuffer f)p=f;
                else if(a[3] instanceof float[] arr){int off=i(a,4);Objects.checkFromIndexSize(off,elements,arr.length);p=ByteBuffer.allocateDirect(Math.multiplyExact(elements,4)).order(ByteOrder.nativeOrder()).asFloatBuffer();p.put(arr,off,elements).flip();}
                else throw new UnsupportedOperationException(n);
                nMatrix4(i(a,0),count,b(a,2),p,offset(p,Math.multiplyExact(elements,4),false,false));return null;
            }
            case "glTexSubImage2D": {
                Buffer p=(Buffer)a[8];int w=i(a,4),h=i(a,5),f=i(a,6),t=i(a,7),bytes=pixelBytes(w,h,f,t,unpackAlignment);
                if((f==0x1906||f==0x190a)&&t==GL20.GL_UNSIGNED_BYTE){nTexSubImage(i(a,0),i(a,1),i(a,2),i(a,3),w,h,GL20.GL_RGBA,t,expand((ByteBuffer)p,w,h,f,bytes),0);return null;}
                nTexSubImage(i(a,0),i(a,1),i(a,2),i(a,3),w,h,f,t,p,offset(p,bytes,false,false));return null;
            }
            case "glGetIntegerv": {
                int[] v=new int[16];nIntegers(i(a,0),v);IntBuffer p=(IntBuffer)a[1];
                int count=i(a,0)==0x0BA2||i(a,0)==0x0C10?4:1;
                for(int j=0;j<count;j++)p.put(p.position()+j,v[j]);
                return null;
            }
            case "glBindAttribLocation": nBindAttrib(i(a,0),i(a,1),(String)a[2]);return null;
            case "glLineWidth": return null; // the core profile only guarantees width one
            case "glHint": case "glReleaseShaderCompiler": return null;
            case "glVertexAttrib4f": nFloats(0,i(a,0),(Float)a[1],(Float)a[2],(Float)a[3],(Float)a[4]);return null;
            case "glClearDepthf": nFloats(1,0,(Float)a[0],0,0,0);return null;
            case "glBlendColor": nFloats(2,0,(Float)a[0],(Float)a[1],(Float)a[2],(Float)a[3]);return null;
            case "glDepthRangef": nFloats(3,0,(Float)a[0],(Float)a[1],0,0);return null;
            case "glPolygonOffset": nFloats(4,0,(Float)a[0],(Float)a[1],0,0);return null;
            case "glUniform1fv": case "glUniform2fv": case "glUniform3fv": case "glUniform4fv":
            case "glUniform1iv": case "glUniform2iv": case "glUniform3iv": case "glUniform4iv": {
                int comps=n.charAt(9)-'0';uniformv(n.charAt(10)=='i'?10+comps:comps,comps,i(a,0),i(a,1),false,a[2],a.length>3?i(a,3):0);return null;
            }
            case "glUniformMatrix2fv": uniformv(22,4,i(a,0),i(a,1),b(a,2),a[3],a.length>4?i(a,4):0);return null;
            case "glUniformMatrix3fv": uniformv(23,9,i(a,0),i(a,1),b(a,2),a[3],a.length>4?i(a,4):0);return null;
            default: throw new UnsupportedOperationException("Unimplemented GL call: "+n);
        }
    }
    static native int nglCreateShader(int a0);
    static native int nglCreateProgram();
    static native int nglGetError();
    static native void nglCompileShader(int a0);
    static native void nglAttachShader(int a0, int a1);
    static native void nglLinkProgram(int a0);
    static native void nglUseProgram(int a0);
    static native void nglDeleteShader(int a0);
    static native void nglDeleteProgram(int a0);
    static native void nglBindBuffer(int a0, int a1);
    static native void nglBindTexture(int a0, int a1);
    static native void nglBindVertexArray(int a0);
    static native void nglEnableVertexAttribArray(int a0);
    static native void nglDisableVertexAttribArray(int a0);
    static native void nglTexParameteri(int a0, int a1, int a2);
    static native void nglTexParameterf(int a0, int a1, float a2);
    static native void nglActiveTexture(int a0);
    static native void nglPixelStorei(int a0, int a1);
    static native void nglBlendFunc(int a0, int a1);
    static native void nglBlendFuncSeparate(int a0, int a1, int a2, int a3);
    static native void nglDepthMask(boolean a0);
    static native void nglEnable(int a0);
    static native void nglDisable(int a0);
    static native void nglClear(int a0);
    static native void nglClearColor(float a0, float a1, float a2, float a3);
    static native int nOutputScale();
    static native void nClientVertices(int index,int size,int type,boolean norm,int stride,Buffer p,int from,int to);
    static native void nEndFrame(int[] out);
    static native int nArtOpen(String pack,int scale);
    static native void nArtUse(boolean on);
    static native void nArtState(int[] out);
    static native void nMergeDraws(boolean on);
    static native void nglViewport(int a0, int a1, int a2, int a3);
    static native void nglUniform1i(int a0, int a1);
    static native void nglUniform1f(int a0, float a1);
    static native void nglUniform2f(int a0, float a1, float a2);
    static native void nglUniform3f(int a0, float a1, float a2, float a3);
    static native void nglUniform4f(int a0, float a1, float a2, float a3, float a4);
    static native void nglDrawArrays(int a0, int a1, int a2);
    static native void nglScissor(int x,int y,int w,int h);
    static native String nString(int name);
    static native int nGen(int kind);
    static native void nDelete(int kind,int id);
    static native void nSource(int shader,String text);
    static native int nObjectParam(boolean program,int id,int param);
    static native String nInfoLog(boolean program,int id);
    static native int nLocation(boolean uniform,int program,String name);
    static native String nActive(boolean uniform,int program,int index,int[] result);
    static native void nBufferData(int target,int bytes,Buffer data,int off,int usage);
    static native void nBufferSubData(int target,int targetOff,int bytes,Buffer data,int off);
    static native void nVertexPointer(int index,int size,int type,boolean norm,int stride,int off);
    static native void nDrawElements(int mode,int count,int type,int off);
    static native void nExpand(Buffer from,int at,int stride,int channels,int w,int h,Buffer to);
    static native void nTexImage(int target,int level,int internal,int w,int h,int border,int format,int type,Buffer data,int off);
    static native void nReadPixels(int x,int y,int w,int h,int format,int type,Buffer data,int off);
    static native void nMatrix4(int location,int count,boolean transpose,Buffer data,int off);
    static native int nInts(int op,int a,int b,int c,int d,int e,int f,int g,int h);
    static native void nFloats(int op,int index,float a,float b,float c,float d);
    static native void nUniformv(int kind,int location,int count,boolean transpose,Buffer data,int off);
    static native void nTexSubImage(int target,int level,int x,int y,int w,int h,int format,int type,Buffer data,int off);
    static native void nIntegers(int name,int[] out);
    static native void nBindAttrib(int program,int index,String name);
}
