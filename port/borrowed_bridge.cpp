// SPDX-License-Identifier: Apache-2.0
#include <jni.h>
#include <SDL.h>
#include <GL/glcorearb.h>
#include <array>
#include <stdexcept>
#include <string>
#include <thread>

namespace {
SDL_Window* window = nullptr;
SDL_GLContext context = nullptr;
std::thread::id owner;
template<class T> T proc(const char* name) {
    T fn = reinterpret_cast<T>(SDL_GL_GetProcAddress(name));
    if(!fn)throw std::runtime_error(std::string("Missing GL entry: ")+name);
    return fn;
}
#define JEK_GL(T,name) ([]()->T{static const T fn=proc<T>(name);return fn;}())
void assert_owner() {
    if(!context || owner!=std::this_thread::get_id())throw std::runtime_error("No current GL context on owning thread");
}
void raise(JNIEnv* env,const std::exception& e) {
    jclass cls=env->FindClass("java/lang/IllegalStateException");
    if(cls)env->ThrowNew(cls,e.what());
}
}
extern "C" JNIEXPORT void JNICALL Java_JekGlBridge_nativeOpen(JNIEnv* env,jclass) {
    try { assert_owner(); } catch(const std::exception& e) { raise(env,e); }
}
extern "C" void jek053_adopt_context(SDL_Window* w,SDL_GLContext c) {
    window=w;context=c;owner=std::this_thread::get_id();
}

extern "C" JNIEXPORT jstring JNICALL Java_JekGlBridge_nativeVersion(JNIEnv* env,jclass) {
    try {
        assert_owner(); const auto value=JEK_GL(PFNGLGETSTRINGPROC,"glGetString")(GL_VERSION);
        if(!value)throw std::runtime_error("GL_VERSION unavailable");
        return env->NewStringUTF(reinterpret_cast<const char*>(value));
    }catch(const std::exception& e){raise(env,e);return nullptr;}
}
extern "C" JNIEXPORT jint JNICALL Java_JekGlBridge_nativeClearAndRead(JNIEnv* env,jclass,jfloat r,jfloat g,jfloat b,jfloat a) {
    try {
        assert_owner();
        auto disable=JEK_GL(PFNGLDISABLEPROC,"glDisable");
        disable(GL_DITHER);disable(GL_BLEND);disable(GL_SCISSOR_TEST);
        int w=0,h=0;SDL_GL_GetDrawableSize(window,&w,&h);
        if(w<=0||h<=0)throw std::runtime_error("No drawable");
        JEK_GL(PFNGLVIEWPORTPROC,"glViewport")(0,0,w,h);
        JEK_GL(PFNGLCLEARCOLORPROC,"glClearColor")(r,g,b,a);
        JEK_GL(PFNGLCLEARPROC,"glClear")(GL_COLOR_BUFFER_BIT);
        std::array<GLubyte,4> value{};
        JEK_GL(PFNGLREADPIXELSPROC,"glReadPixels")(w/2,h/2,1,1,GL_RGBA,GL_UNSIGNED_BYTE,value.data());
        if(JEK_GL(PFNGLGETERRORPROC,"glGetError")()!=GL_NO_ERROR)throw std::runtime_error("GL clear/read failed");
        unsigned packed=(unsigned(value[0])<<24)|(unsigned(value[1])<<16)|(unsigned(value[2])<<8)|unsigned(value[3]);
        return static_cast<jint>(packed);
    }catch(const std::exception& e){raise(env,e);return 0;}
}
extern "C" JNIEXPORT void JNICALL Java_JekGlBridge_nativeClose(JNIEnv* env,jclass) {
    try{assert_owner();window=nullptr;context=nullptr;owner={};}catch(const std::exception& e){raise(env,e);}
}

extern "C" JNIEXPORT jint JNICALL Java_JekGlBridge_nativeDrawableSize(JNIEnv* e,jclass,jboolean width) {
    try { assert_owner();int w=0,h=0;SDL_GL_GetDrawableSize(window,&w,&h);if(w<4||h<4)throw std::runtime_error("Invalid drawable size");return width?w:h; }
    catch(const std::exception& x){raise(e,x);return 0;}
}
extern "C" JNIEXPORT void JNICALL Java_JekGlBridge_nativePresent(JNIEnv* e,jclass) {
    try{assert_owner();SDL_GL_SwapWindow(window);}
    catch(const std::exception& x){raise(e,x);}
}
