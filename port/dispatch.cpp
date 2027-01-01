// SPDX-License-Identifier: Apache-2.0
// Reuse qualified single-context ABI; separate host test, no game payload.
#include <cstdio>
#include <cmath>
#include <deque>
#include <mutex>
#include <algorithm>
#include "borrowed_bridge.cpp"
#include <vector>
#include <cstdio>
#include <cstring>
#include <unordered_map>
#include <cstdint>
namespace {
struct Utf {
    JNIEnv* env; jstring s; const char* p;
    Utf(JNIEnv* e,jstring v):env(e),s(v),p(v?e->GetStringUTFChars(v,nullptr):nullptr){if(!p)throw std::runtime_error("GL string required");}
    ~Utf(){env->ReleaseStringUTFChars(s,p);}
};
void* data(JNIEnv* e,jobject b,jint off) {
    if(!b)return nullptr;
    auto* p=static_cast<unsigned char*>(e->GetDirectBufferAddress(b));
    if(!p||off<0)throw std::runtime_error("Invalid direct buffer");
    return p+off;
}
// libGDX re-sends unchanged sprite indices on every flush. Writing to a buffer the GPU is
// reading stalls, so an index range identical to the last upload is skipped.
std::unordered_map<GLuint,std::vector<unsigned char>> index_shadow;
GLuint bound_indices();
bool same_indices(jint dest,jint bytes,const void* p){
    if(dest<0||bytes<=0||!p)return false;
    auto& shadow=index_shadow[bound_indices()];
    const size_t from=static_cast<size_t>(dest),n=static_cast<size_t>(bytes);
    if(shadow.size()>=from+n&&std::memcmp(shadow.data()+from,p,n)==0)return true;
    if(from<=shadow.size()){
        if(shadow.size()<from+n)shadow.resize(from+n);
        std::memcpy(shadow.data()+from,p,n);
    }else shadow.clear();
    return false;
}
// The game lays itself out for 1920x1080. On a 4K screen its viewport and scissor boxes are doubled, but only
// while it draws to the screen: its light map buffers keep their own size.
int output_scale=1;bool on_screen=true;
int scaled(jint v){return on_screen?v*output_scale:v;}
#include "batch.inc"
#include "hd.inc"
}
extern "C" JNIEXPORT jint JNICALL Java_GdxGlDispatch_nOutputScale(JNIEnv* env,jclass) { try { ready(); int w=0,h=0;SDL_GL_GetDrawableSize(window,&w,&h);output_scale=w==3840&&h==2160?2:1;return output_scale; } catch(const std::exception& e){raise(env,e);return 1;} }
extern "C" JNIEXPORT jint JNICALL Java_GdxGlDispatch_nglCreateShader(JNIEnv* env,jclass,jint a0) { try { ready(); return static_cast<jint>(JEK_GL(PFNGLCREATESHADERPROC,"glCreateShader")(a0)); } catch(const std::exception& e){raise(env,e);return 0;} }
extern "C" JNIEXPORT jint JNICALL Java_GdxGlDispatch_nglCreateProgram(JNIEnv* env,jclass) { try { ready(); return static_cast<jint>(JEK_GL(PFNGLCREATEPROGRAMPROC,"glCreateProgram")()); } catch(const std::exception& e){raise(env,e);return 0;} }
extern "C" JNIEXPORT jint JNICALL Java_GdxGlDispatch_nglGetError(JNIEnv* env,jclass) { try { ready(); return static_cast<jint>(JEK_GL(PFNGLGETERRORPROC,"glGetError")()); } catch(const std::exception& e){raise(env,e);return 0;} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglCompileShader(JNIEnv* env,jclass,jint a0) { try { ready(); JEK_GL(PFNGLCOMPILESHADERPROC,"glCompileShader")(a0); } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglAttachShader(JNIEnv* env,jclass,jint a0,jint a1) { try { ready(); JEK_GL(PFNGLATTACHSHADERPROC,"glAttachShader")(a0,a1);auto k=batch::shaders.find(static_cast<GLuint>(a1));batch::attached[static_cast<GLuint>(a0)]|=k==batch::shaders.end()||k->second==0?4:k->second; } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglLinkProgram(JNIEnv* env,jclass,jint a0) { try { ready(); JEK_GL(PFNGLLINKPROGRAMPROC,"glLinkProgram")(a0);batch::linked(static_cast<GLuint>(a0)); } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglUseProgram(JNIEnv* env,jclass,jint a0) { try { remembered();batch::want.program=static_cast<GLuint>(a0); } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglDeleteShader(JNIEnv* env,jclass,jint a0) { try { ready(); JEK_GL(PFNGLDELETESHADERPROC,"glDeleteShader")(a0); } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglDeleteProgram(JNIEnv* env,jclass,jint a0) { try { ready(); JEK_GL(PFNGLDELETEPROGRAMPROC,"glDeleteProgram")(a0);batch::programs.erase(static_cast<GLuint>(a0));batch::attached.erase(static_cast<GLuint>(a0)); } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglBindBuffer(JNIEnv* env,jclass,jint a0,jint a1) { try { remembered();if(a0==GL_ARRAY_BUFFER)batch::want.array=static_cast<GLuint>(a1);else if(a0==GL_ELEMENT_ARRAY_BUFFER)batch::want_index[batch::want.vao]=static_cast<GLuint>(a1);else{batch::sync();JEK_GL(PFNGLBINDBUFFERPROC,"glBindBuffer")(a0,a1);} } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglBindTexture(JNIEnv* env,jclass,jint a0,jint a1) { try { remembered();if(a0==GL_TEXTURE_2D&&batch::want.active<batch::UNITS)batch::want.tex[batch::want.active]=static_cast<GLuint>(a1);else{batch::sync();JEK_GL(PFNGLBINDTEXTUREPROC,"glBindTexture")(a0,a1);} } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglBindVertexArray(JNIEnv* env,jclass,jint a0) { try { remembered();batch::want.vao=static_cast<GLuint>(a0); } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglEnableVertexAttribArray(JNIEnv* env,jclass,jint a0) { try { ready(); JEK_GL(PFNGLENABLEVERTEXATTRIBARRAYPROC,"glEnableVertexAttribArray")(a0); } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglDisableVertexAttribArray(JNIEnv* env,jclass,jint a0) { try { ready(); JEK_GL(PFNGLDISABLEVERTEXATTRIBARRAYPROC,"glDisableVertexAttribArray")(a0); } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglTexParameteri(JNIEnv* env,jclass,jint a0,jint a1,jint a2) { try { ready(); JEK_GL(PFNGLTEXPARAMETERIPROC,"glTexParameteri")(a0,a1,a2); } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglTexParameterf(JNIEnv* env,jclass,jint a0,jint a1,jfloat a2) { try { ready(); JEK_GL(PFNGLTEXPARAMETERFPROC,"glTexParameterf")(a0,a1,a2); } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglActiveTexture(JNIEnv* env,jclass,jint a0) { try { remembered();if(a0<GL_TEXTURE0||a0>=GL_TEXTURE0+batch::UNITS)throw std::runtime_error("Texture unit");batch::want.active=a0-GL_TEXTURE0; } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglPixelStorei(JNIEnv* env,jclass,jint a0,jint a1) { try { ready(); JEK_GL(PFNGLPIXELSTOREIPROC,"glPixelStorei")(a0,a1); } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglBlendFunc(JNIEnv* env,jclass,jint a0,jint a1) { try { remembered();batch::want.func[0]=batch::want.func[2]=static_cast<GLenum>(a0);batch::want.func[1]=batch::want.func[3]=static_cast<GLenum>(a1); } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglBlendFuncSeparate(JNIEnv* env,jclass,jint a0,jint a1,jint a2,jint a3) { try { remembered();batch::want.func[0]=static_cast<GLenum>(a0);batch::want.func[1]=static_cast<GLenum>(a1);batch::want.func[2]=static_cast<GLenum>(a2);batch::want.func[3]=static_cast<GLenum>(a3); } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglDepthMask(JNIEnv* env,jclass,jboolean a0) { try { remembered();batch::want.depth=a0?1:0; } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglEnable(JNIEnv* env,jclass,jint a0) { try { remembered();if(a0==GL_BLEND)batch::want.blend=1;else{batch::sync();JEK_GL(PFNGLENABLEPROC,"glEnable")(a0);} } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglDisable(JNIEnv* env,jclass,jint a0) { try { remembered();if(a0==GL_BLEND)batch::want.blend=0;else{batch::sync();JEK_GL(PFNGLDISABLEPROC,"glDisable")(a0);} } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglClear(JNIEnv* env,jclass,jint a0) { try { ready(); JEK_GL(PFNGLCLEARPROC,"glClear")(a0); } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglClearColor(JNIEnv* env,jclass,jfloat a0,jfloat a1,jfloat a2,jfloat a3) { try { ready(); JEK_GL(PFNGLCLEARCOLORPROC,"glClearColor")(a0,a1,a2,a3); } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglViewport(JNIEnv* env,jclass,jint a0,jint a1,jint a2,jint a3) { try { remembered();const int x=scaled(a0),y=scaled(a1),w=scaled(a2),h=scaled(a3);if(!same_box(batch::view,x,y,w,h)){batch::sync();JEK_GL(PFNGLVIEWPORTPROC,"glViewport")(x,y,w,h);} } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglUniform1i(JNIEnv* env,jclass,jint a0,jint a1) { try { remembered();auto p=batch::programs.find(batch::want.program);if(p!=batch::programs.end()&&a0==p->second.sampler){if(a1==0)return;batch::sync();batch::programs.erase(p);}else batch::sync();JEK_GL(PFNGLUNIFORM1IPROC,"glUniform1i")(a0,a1); } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglUniform1f(JNIEnv* env,jclass,jint a0,jfloat a1) { try { ready(); JEK_GL(PFNGLUNIFORM1FPROC,"glUniform1f")(a0,a1); } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglUniform2f(JNIEnv* env,jclass,jint a0,jfloat a1,jfloat a2) { try { ready(); JEK_GL(PFNGLUNIFORM2FPROC,"glUniform2f")(a0,a1,a2); } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglUniform3f(JNIEnv* env,jclass,jint a0,jfloat a1,jfloat a2,jfloat a3) { try { ready(); JEK_GL(PFNGLUNIFORM3FPROC,"glUniform3f")(a0,a1,a2,a3); } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglUniform4f(JNIEnv* env,jclass,jint a0,jfloat a1,jfloat a2,jfloat a3,jfloat a4) { try { ready(); JEK_GL(PFNGLUNIFORM4FPROC,"glUniform4f")(a0,a1,a2,a3,a4); } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglDrawArrays(JNIEnv* env,jclass,jint a0,jint a1,jint a2) { try { ready();batch::client_from=nullptr;batch::upload_held();++batch::draws_in;++batch::draws_out; JEK_GL(PFNGLDRAWARRAYSPROC,"glDrawArrays")(a0,a1,a2); } catch(const std::exception& e){raise(env,e);} }
extern "C" JNIEXPORT jstring JNICALL Java_GdxGlDispatch_nString(JNIEnv* e,jclass,jint name){
    try{ready();auto p=JEK_GL(PFNGLGETSTRINGPROC,"glGetString")(name);return p?e->NewStringUTF(reinterpret_cast<const char*>(p)):nullptr;}catch(const std::exception& x){raise(e,x);return nullptr;}
}
extern "C" JNIEXPORT jint JNICALL Java_GdxGlDispatch_nGen(JNIEnv* e,jclass,jint k){
    try{ready();GLuint id=0;if(k==0)JEK_GL(PFNGLGENTEXTURESPROC,"glGenTextures")(1,&id);else if(k==1)JEK_GL(PFNGLGENBUFFERSPROC,"glGenBuffers")(1,&id);else if(k==2)JEK_GL(PFNGLGENVERTEXARRAYSPROC,"glGenVertexArrays")(1,&id);else throw std::runtime_error("Unknown GL object kind");return id;}catch(const std::exception& x){raise(e,x);return 0;}
}
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nDelete(JNIEnv* e,jclass,jint k,jint v){
    try{ready();GLuint id=v;if(k==0){batch::forget_texture(id);hd::by_texture.erase(id);JEK_GL(PFNGLDELETETEXTURESPROC,"glDeleteTextures")(1,&id);}else if(k==1){index_shadow.erase(id);batch::forget_buffer(id);JEK_GL(PFNGLDELETEBUFFERSPROC,"glDeleteBuffers")(1,&id);}else if(k==2){batch::forget_vao(id);JEK_GL(PFNGLDELETEVERTEXARRAYSPROC,"glDeleteVertexArrays")(1,&id);}else throw std::runtime_error("Unknown GL object kind");}catch(const std::exception& x){raise(e,x);}
}
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nSource(JNIEnv* e,jclass,jint id,jstring s){
    try{ready();Utf u(e,s);JEK_GL(PFNGLSHADERSOURCEPROC,"glShaderSource")(id,1,&u.p,nullptr);batch::shaders[static_cast<GLuint>(id)]=batch::classify(u.p);}catch(const std::exception& x){raise(e,x);}
}
static GLint objectParam(bool program,GLuint id,GLenum param){GLint value=0;if(program)JEK_GL(PFNGLGETPROGRAMIVPROC,"glGetProgramiv")(id,param,&value);else JEK_GL(PFNGLGETSHADERIVPROC,"glGetShaderiv")(id,param,&value);return value;}
extern "C" JNIEXPORT jint JNICALL Java_GdxGlDispatch_nObjectParam(JNIEnv* e,jclass,jboolean program,jint id,jint param){
    try{ready();return objectParam(program,id,param);}catch(const std::exception& x){raise(e,x);return 0;}
}
extern "C" JNIEXPORT jstring JNICALL Java_GdxGlDispatch_nInfoLog(JNIEnv* e,jclass,jboolean program,jint id){
    try{ready();GLint len=objectParam(program,id,GL_INFO_LOG_LENGTH);if(len<=1)return e->NewStringUTF("");std::vector<GLchar> b(len);if(program)JEK_GL(PFNGLGETPROGRAMINFOLOGPROC,"glGetProgramInfoLog")(id,len,nullptr,b.data());else JEK_GL(PFNGLGETSHADERINFOLOGPROC,"glGetShaderInfoLog")(id,len,nullptr,b.data());return e->NewStringUTF(b.data());}catch(const std::exception& x){raise(e,x);return nullptr;}
}
extern "C" JNIEXPORT jint JNICALL Java_GdxGlDispatch_nLocation(JNIEnv* e,jclass,jboolean uniform,jint id,jstring name){
    try{ready();Utf u(e,name);return uniform?JEK_GL(PFNGLGETUNIFORMLOCATIONPROC,"glGetUniformLocation")(id,u.p):JEK_GL(PFNGLGETATTRIBLOCATIONPROC,"glGetAttribLocation")(id,u.p);}catch(const std::exception& x){raise(e,x);return -1;}
}
extern "C" JNIEXPORT jstring JNICALL Java_GdxGlDispatch_nActive(JNIEnv* e,jclass,jboolean uniform,jint id,jint index,jintArray result){
    try{ready();GLint len=objectParam(true,id,uniform?GL_ACTIVE_UNIFORM_MAX_LENGTH:GL_ACTIVE_ATTRIBUTE_MAX_LENGTH);if(len<=0)throw std::runtime_error("No active shader variable");std::vector<GLchar> name(len);GLint size=0;GLenum type=0;if(uniform)JEK_GL(PFNGLGETACTIVEUNIFORMPROC,"glGetActiveUniform")(id,index,len,nullptr,&size,&type,name.data());else JEK_GL(PFNGLGETACTIVEATTRIBPROC,"glGetActiveAttrib")(id,index,len,nullptr,&size,&type,name.data());jint out[2]={size,static_cast<jint>(type)};e->SetIntArrayRegion(result,0,2,out);if(e->ExceptionCheck())return nullptr;return e->NewStringUTF(name.data());}catch(const std::exception& x){raise(e,x);return nullptr;}
}
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nBufferData(JNIEnv* e,jclass,jint t,jint bytes,jobject p,jint off,jint usage){
    try{remembered();void* from=data(e,p,off);
        if(t==GL_ARRAY_BUFFER&&from&&bytes>0&&batch::want.array&&batch::programs.count(batch::want.program)){
            auto* b=static_cast<unsigned char*>(from);auto& h=batch::held[batch::want.array];
            h.bytes.assign(b,b+bytes);h.usage=static_cast<GLenum>(usage);h.dirty=true;batch::source[batch::want.vao]=batch::want.array;return;
        }
        batch::sync();if(t==GL_ELEMENT_ARRAY_BUFFER)index_shadow.erase(bound_indices());else if(t==GL_ARRAY_BUFFER)batch::held.erase(batch::want.array);
        JEK_GL(PFNGLBUFFERDATAPROC,"glBufferData")(t,bytes,from,usage);}catch(const std::exception& x){raise(e,x);}
}
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nBufferSubData(JNIEnv* e,jclass,jint t,jint dest,jint bytes,jobject p,jint off){
    try{remembered();void* source=data(e,p,off);if(t==GL_ELEMENT_ARRAY_BUFFER&&same_indices(dest,bytes,source))return;batch::sync();if(t==GL_ARRAY_BUFFER)batch::upload_held();JEK_GL(PFNGLBUFFERSUBDATAPROC,"glBufferSubData")(t,dest,bytes,source);}catch(const std::exception& x){raise(e,x);}
}
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nVertexPointer(JNIEnv* e,jclass,jint index,jint size,jint type,jboolean norm,jint stride,jint off){
    try{ready();batch::pointer(size,static_cast<GLenum>(type),stride,off);JEK_GL(PFNGLVERTEXATTRIBPOINTERPROC,"glVertexAttribPointer")(index,size,type,norm?GL_TRUE:GL_FALSE,stride,reinterpret_cast<const void*>(static_cast<uintptr_t>(off)));}catch(const std::exception& x){raise(e,x);}
}
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nDrawElements(JNIEnv* e,jclass,jint mode,jint count,jint type,jint off){
    try{remembered();++batch::draws_in;batch::client_from=nullptr;if(batch::draw(static_cast<GLenum>(mode),count,static_cast<GLenum>(type),off))return;batch::sync();batch::upload_held();++batch::draws_out;JEK_GL(PFNGLDRAWELEMENTSPROC,"glDrawElements")(mode,count,type,reinterpret_cast<const void*>(static_cast<uintptr_t>(off)));}catch(const std::exception& x){raise(e,x);}
}
#include "art-sample.inc"
/** Alpha or grey+alpha to RGBA. The Java side has checked both sizes. */
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nExpand(JNIEnv* e,jclass,jobject source,jint at,jint stride,jint channels,jint w,jint h,jobject target){
    try{const auto* from=static_cast<const unsigned char*>(data(e,source,at));auto* to=static_cast<unsigned char*>(data(e,target,0));
        if(!from||!to||e->GetDirectBufferCapacity(target)<static_cast<jlong>(w)*h*4)throw std::runtime_error("Invalid picture buffer");
        for(jint y=0;y<h;y++,from+=stride)for(jint x=0;x<w;x++,to+=4){const unsigned char* p=from+x*channels;to[0]=to[1]=to[2]=channels==1?255:p[0];to[3]=p[channels-1];}
    }catch(const std::exception& x){raise(e,x);}
}
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nTexImage(JNIEnv* e,jclass,jint t,jint l,jint in,jint w,jint h,jint border,jint f,jint ty,jobject p,jint off){
    try{ready();const void* from=data(e,p,off);
#ifdef JEK_ART_SAMPLE
        if(l==0&&from&&art_sample::upload(static_cast<GLenum>(t),w,h,static_cast<GLenum>(f),static_cast<GLenum>(ty),from))return;
#endif
        if(l==0&&t==GL_TEXTURE_2D&&batch::want.active<batch::UNITS){GLint row=4;JEK_GL(PFNGLGETINTEGERVPROC,"glGetIntegerv")(GL_UNPACK_ALIGNMENT,&row);
            hd::uploaded(batch::want.tex[batch::want.active],w,h,static_cast<GLenum>(f),static_cast<GLenum>(ty),row,from);}
        JEK_GL(PFNGLTEXIMAGE2DPROC,"glTexImage2D")(t,l,in,w,h,border,f,ty,from);}catch(const std::exception& x){raise(e,x);}
}
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nReadPixels(JNIEnv* e,jclass,jint x,jint y,jint w,jint h,jint f,jint ty,jobject p,jint off){
    try{ready();JEK_GL(PFNGLREADPIXELSPROC,"glReadPixels")(x,y,w,h,f,ty,data(e,p,off));}catch(const std::exception& ex){raise(e,ex);}
}
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nMatrix4(JNIEnv* e,jclass,jint loc,jint count,jboolean tr,jobject p,jint off){
    try{remembered();auto* m=static_cast<const GLfloat*>(data(e,p,off));auto known=batch::programs.find(batch::want.program);
        if(known!=batch::programs.end()&&loc==known->second.matrix&&count==1&&!tr){std::memcpy(known->second.m,m,sizeof(known->second.m));known->second.dirty=true;return;}
        batch::sync();JEK_GL(PFNGLUNIFORMMATRIX4FVPROC,"glUniformMatrix4fv")(loc,count,tr?GL_TRUE:GL_FALSE,m);}catch(const std::exception& x){raise(e,x);}
}

extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nglScissor(JNIEnv* e,jclass,jint x,jint y,jint w,jint h){
    try{remembered();const int x0=scaled(x),y0=scaled(y),w0=scaled(w),h0=scaled(h);if(!same_box(batch::clip,x0,y0,w0,h0)){batch::sync();JEK_GL(PFNGLSCISSORPROC,"glScissor")(x0,y0,w0,h0);}}
    catch(const std::exception& ex){raise(e,ex);}
}
#ifdef JEK_ART_SAMPLE
namespace art_sample{void used(const float*,const jint*,const jint*,int);}
#endif
// One call for a whole SpriteBatch.flush: runs of quads, each with its texture.
extern "C" JNIEXPORT void JNICALL Java_com_badlogic_gdx_graphics_g2d_JekSprites_draw(JNIEnv* e,jclass,jfloatArray vertices,jint count,jintArray texture,jintArray end,jint runs,jfloatArray matrix,jboolean blend,jint src,jint dst,jint srcAlpha,jint dstAlpha){
    try{
        remembered();static std::vector<jfloat> v;static jint tex[256],ends[256];jfloat m[16];
        if(runs<1||runs>256||count<1||count%20!=0)throw std::runtime_error("Sprite runs");
        if(v.size()<static_cast<size_t>(count))v.resize(static_cast<size_t>(count));
        e->GetFloatArrayRegion(vertices,0,count,v.data());e->GetIntArrayRegion(texture,0,runs,tex);e->GetIntArrayRegion(end,0,runs,ends);e->GetFloatArrayRegion(matrix,0,16,m);
        if(e->ExceptionCheck())return;
        if(ends[runs-1]!=count)throw std::runtime_error("Sprite runs end");
        batch::want.blend=blend?1:0;
        if(blend&&src!=-1){batch::want.func[0]=static_cast<GLenum>(src);batch::want.func[1]=static_cast<GLenum>(dst);batch::want.func[2]=static_cast<GLenum>(srcAlpha);batch::want.func[3]=static_cast<GLenum>(dstAlpha);}
#ifdef JEK_ART_SAMPLE
        art_sample::used(v.data(),tex,ends,runs);
#endif
        batch::sprites(v.data(),tex,ends,runs,m);
        batch::want.tex[batch::want.active]=static_cast<GLuint>(tex[runs-1]);
    }catch(const std::exception& x){raise(e,x);}
}
// Attributes of a mesh kept in Java memory: they share one upload until the next draw.
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nClientVertices(JNIEnv* e,jclass,jint index,jint size,jint type,jboolean norm,jint stride,jobject p,jint from,jint to){
    try{
        ready();auto* base=static_cast<const char*>(e->GetDirectBufferAddress(p));if(!base||from<0||to<=from)throw std::runtime_error("Client vertices");
        if(!batch::client)JEK_GL(PFNGLGENBUFFERSPROC,"glGenBuffers")(1,&batch::client);
        JEK_GL(PFNGLBINDBUFFERPROC,"glBindBuffer")(GL_ARRAY_BUFFER,batch::client);batch::real.array=batch::client;
        if(batch::client_from!=base||batch::client_bytes!=static_cast<size_t>(to)){
            JEK_GL(PFNGLBUFFERDATAPROC,"glBufferData")(GL_ARRAY_BUFFER,to,base,GL_STREAM_DRAW);batch::client_from=base;batch::client_bytes=static_cast<size_t>(to);
        }
        batch::layout[batch::want.vao]=8;
        JEK_GL(PFNGLVERTEXATTRIBPOINTERPROC,"glVertexAttribPointer")(static_cast<GLuint>(index),size,static_cast<GLenum>(type),norm,stride,reinterpret_cast<const void*>(static_cast<intptr_t>(from)));
        batch::want.array=0;
    }catch(const std::exception& x){raise(e,x);}
}
// Sends waiting sprites before the picture is shown. out: draws asked, draws sent, microseconds spent sending.
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nEndFrame(JNIEnv* e,jclass,jintArray out){
    try{ready();hd::turn();jint v[3]={batch::draws_in,batch::draws_out,static_cast<jint>(batch::busy/1000)};batch::draws_in=batch::draws_out=0;batch::busy=0;e->SetIntArrayRegion(out,0,3,v);}catch(const std::exception& x){raise(e,x);}
}
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nMergeDraws(JNIEnv*,jclass,jboolean on){batch::enabled=on;}
#include "extra_gl.inc"
#include "audio.inc"
#include "matrix.inc"

/** 0: no enhanced art here. 1: it is there. */
extern "C" JNIEXPORT jint JNICALL Java_GdxGlDispatch_nArtOpen(JNIEnv* e,jclass,jstring name,jint scale){
    const char* n=e->GetStringUTFChars(name,nullptr);if(!n)return 0;
    jint ok=0;try{ready();ok=hd::open(n,scale)?1:0;}catch(const std::exception& x){raise(e,x);}
    e->ReleaseStringUTFChars(name,n);return ok;
}
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nArtUse(JNIEnv*,jclass,jboolean on){hd::enabled=on!=JNI_FALSE;}
/** pictures known, pages loaded so far, pages given up again, big textures, refused */
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nArtState(JNIEnv* e,jclass,jintArray out){
    jint v[5]={static_cast<jint>(hd::by_texture.size()),hd::loaded,hd::dropped,hd::arrays,hd::failed?1:0};e->SetIntArrayRegion(out,0,5,v);
}
