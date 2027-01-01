// SPDX-License-Identifier: GPL-3.0-or-later
#pragma once
#include "jni_checks.hpp"
#include <cstdio>
#include <cstring>
#include <cstdlib>
namespace jek_java_texture_bridge {
// Expected GL order: bottom-left orange, bottom-right white, top-left magenta, top-right cyan.
inline constexpr unsigned char expected[16]={255,128,0,255,255,255,255,255,255,0,255,255,0,255,255,255};
inline unsigned char* pixels=nullptr;
inline int width=0,height=0;
inline bool ready=false;
inline void reset(){std::free(pixels);pixels=nullptr;width=height=0;ready=false;}
inline jboolean JNICALL receive(JNIEnv* e,jclass,jint w,jint h,jbyteArray bytes){
 if(ready||!bytes||w<2||h<2||w>320||h>240)return JNI_FALSE;
 const size_t len=static_cast<size_t>(w)*static_cast<size_t>(h)*4;
 if(e->GetArrayLength(bytes)!=static_cast<jsize>(len)||e->ExceptionCheck())return JNI_FALSE;
 auto* copy=static_cast<unsigned char*>(std::malloc(len));if(!copy)return JNI_FALSE;
 e->GetByteArrayRegion(bytes,0,static_cast<jsize>(len),reinterpret_cast<jbyte*>(copy));
 if(e->ExceptionCheck()){std::free(copy);return JNI_FALSE;}
 pixels=copy;width=w;height=h;ready=true;return JNI_TRUE;
}
inline bool register_pixels(JNIEnv*e,jclass cls){
 JNINativeMethod m{const_cast<char*>("nativePixels"),const_cast<char*>("(II[B)Z"),reinterpret_cast<void*>(&receive)};
 return e->RegisterNatives(cls,&m,1)==JNI_OK;
}
inline int run(JNIEnv* e,const char* path,void(*note)(const char*),int(*reg)(JNIEnv*,jclass)){
 unsigned char bytes[65536];FILE*f=std::fopen(path,"rb");size_t n=f?std::fread(bytes,1,sizeof(bytes),f):0;bool bad=!f||std::ferror(f)||!std::feof(f);if(f)std::fclose(f);
 if(bad){note("JAVA TEXTURE class read FAIL");return 1;}
 reset();
 int rc=ps5_lts_probe::run(e,bytes,n,note,reg);
 if(e->ExceptionCheck()){e->ExceptionDescribe();e->ExceptionClear();rc=1;}
 char msg[128];std::snprintf(msg,sizeof(msg),"JAVA TEXTURE JNI HANDOFF %s dimensions=%dx%d bytes=%zu",rc==0&&ready?"PASS":"FAIL",width,height,static_cast<size_t>(width)*height*4);note(msg);
 return rc==0&&ready?0:1;
}
}
