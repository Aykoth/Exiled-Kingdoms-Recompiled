// SPDX-License-Identifier: Apache-2.0
#include <jni.h>
#include <SDL.h>
#include <GL/glcorearb.h>
#include <array>
#include <cstdio>
#include <cstdlib>
#include <stdexcept>
#include <string>
#include <thread>

namespace {
SDL_Window* window = nullptr;
SDL_GLContext context = nullptr;
std::thread::id owner;
bool initialized = false;
template<class T> T proc(const char* name) {
    T fn = reinterpret_cast<T>(SDL_GL_GetProcAddress(name));
    if(!fn)throw std::runtime_error(std::string("Missing GL entry: ")+name);
    return fn;
}
void assert_owner() {
    if(!context || owner!=std::this_thread::get_id())throw std::runtime_error("No current GL context on owning thread");
}
void close_context() {
    if(context)SDL_GL_DeleteContext(context);
    if(window)SDL_DestroyWindow(window);
    if(initialized)SDL_QuitSubSystem(SDL_INIT_VIDEO);
    context=nullptr; window=nullptr; initialized=false; owner={};
}
void raise(JNIEnv* env,const std::exception& e) {
    jclass cls=env->FindClass("java/lang/IllegalStateException");
    if(cls)env->ThrowNew(cls,e.what());
}
}
extern "C" JNIEXPORT void JNICALL Java_JekGlBridge_nativeOpen(JNIEnv* env,jclass) {
    if(context) {
        std::runtime_error failure("GL context already open"); raise(env,failure); return;
    }
    try {
        SDL_SetMainReady();
#ifdef _WIN32
        SDL_SetHint(SDL_HINT_WINDOWS_DPI_AWARENESS,"permonitorv2"); // real pixels, whatever size Windows draws text at
#endif
        if(SDL_InitSubSystem(SDL_INIT_VIDEO))throw std::runtime_error(SDL_GetError());
        initialized=true;
        auto attr=[](SDL_GLattr a,int v) {if(SDL_GL_SetAttribute(a,v))throw std::runtime_error(SDL_GetError());};
        attr(SDL_GL_CONTEXT_MAJOR_VERSION,3); attr(SDL_GL_CONTEXT_MINOR_VERSION,3);
        attr(SDL_GL_CONTEXT_PROFILE_MASK,SDL_GL_CONTEXT_PROFILE_CORE);
        attr(SDL_GL_RED_SIZE,8);attr(SDL_GL_GREEN_SIZE,8);attr(SDL_GL_BLUE_SIZE,8);attr(SDL_GL_ALPHA_SIZE,8);
        #ifdef JEK_PS5_TARGET
        window=SDL_CreateWindow("JEK-004 JNI smoke",0,0,1920,1080,SDL_WINDOW_OPENGL|SDL_WINDOW_SHOWN);
#else
        const char* size=getenv("JEK_SIZE");int w=1920,h=1080;   // tests: a hidden window; JEK_SIZE=1280x800
        if(getenv("JEK_4K")){w=3840;h=2160;}
        if(size&&(std::sscanf(size,"%dx%d",&w,&h)!=2||w<640||h<400))throw std::runtime_error("JEK_SIZE");
        #ifdef JEK_DESKTOP
        window=SDL_CreateWindow("Exiled Kingdoms Recompiled",SDL_WINDOWPOS_CENTERED,SDL_WINDOWPOS_CENTERED,w,h,SDL_WINDOW_OPENGL|SDL_WINDOW_SHOWN|(size?0:SDL_WINDOW_FULLSCREEN_DESKTOP));
        #else
        window=SDL_CreateWindow("JEK-004 JNI smoke",0,0,w,h,SDL_WINDOW_OPENGL|SDL_WINDOW_HIDDEN);
        #endif
#endif
        if(!window)throw std::runtime_error(SDL_GetError());
        context=SDL_GL_CreateContext(window);
        if(!context || SDL_GL_MakeCurrent(window,context))throw std::runtime_error(SDL_GetError());
        owner=std::this_thread::get_id();
        auto get=proc<PFNGLGETINTEGERVPROC>("glGetIntegerv");
        GLint major=0,minor=0,profile=0;get(GL_MAJOR_VERSION,&major);get(GL_MINOR_VERSION,&minor);get(GL_CONTEXT_PROFILE_MASK,&profile);
        if(major<3||(major==3&&minor<3)||!(profile&GL_CONTEXT_CORE_PROFILE_BIT))throw std::runtime_error("Expected GL 3.3+ core");
    } catch(const std::exception& e){close_context();raise(env,e);}
}
extern "C" JNIEXPORT jstring JNICALL Java_JekGlBridge_nativeVersion(JNIEnv* env,jclass) {
    try {
        assert_owner(); const auto value=proc<PFNGLGETSTRINGPROC>("glGetString")(GL_VERSION);
        if(!value)throw std::runtime_error("GL_VERSION unavailable");
        return env->NewStringUTF(reinterpret_cast<const char*>(value));
    }catch(const std::exception& e){raise(env,e);return nullptr;}
}
extern "C" JNIEXPORT jint JNICALL Java_JekGlBridge_nativeClearAndRead(JNIEnv* env,jclass,jfloat r,jfloat g,jfloat b,jfloat a) {
    try {
        assert_owner();
        auto disable=proc<PFNGLDISABLEPROC>("glDisable");
        disable(GL_DITHER);disable(GL_BLEND);disable(GL_SCISSOR_TEST);
        int w=0,h=0;SDL_GL_GetDrawableSize(window,&w,&h);
        if(w<=0||h<=0)throw std::runtime_error("No drawable");
        proc<PFNGLVIEWPORTPROC>("glViewport")(0,0,w,h);
        proc<PFNGLCLEARCOLORPROC>("glClearColor")(r,g,b,a);
        proc<PFNGLCLEARPROC>("glClear")(GL_COLOR_BUFFER_BIT);
        std::array<GLubyte,4> value{};
        proc<PFNGLREADPIXELSPROC>("glReadPixels")(w/2,h/2,1,1,GL_RGBA,GL_UNSIGNED_BYTE,value.data());
        if(proc<PFNGLGETERRORPROC>("glGetError")()!=GL_NO_ERROR)throw std::runtime_error("GL clear/read failed");
        unsigned packed=(unsigned(value[0])<<24)|(unsigned(value[1])<<16)|(unsigned(value[2])<<8)|unsigned(value[3]);
        return static_cast<jint>(packed);
    }catch(const std::exception& e){raise(env,e);return 0;}
}
extern "C" JNIEXPORT void JNICALL Java_JekGlBridge_nativeClose(JNIEnv* env,jclass) {
    try{assert_owner();close_context();}catch(const std::exception& e){raise(env,e);}
}

extern "C" JNIEXPORT jint JNICALL Java_JekGlBridge_nativeDrawableSize(JNIEnv* e,jclass,jboolean width) {
    try { assert_owner();int w=0,h=0;SDL_GL_GetDrawableSize(window,&w,&h);if(w<4||h<4)throw std::runtime_error("Invalid drawable size");return width?w:h; }
    catch(const std::exception& x){raise(e,x);return 0;}
}
extern "C" JNIEXPORT void JNICALL Java_JekGlBridge_nativePresent(JNIEnv* e,jclass) {
    try{assert_owner();SDL_GL_SwapWindow(window);}
    catch(const std::exception& x){raise(e,x);}
}
