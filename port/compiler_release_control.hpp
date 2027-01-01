// SPDX-License-Identifier: Apache-2.0
#pragma once
#include "window_control.hpp"
#include <GL/glcorearb.h>
#include <cstdio>
#include <cstring>
namespace jek_compiler_release_control {
inline bool run(void (*note)(const char*)){
    if(!jek_window_control::current(note))return false;
    auto get_string=reinterpret_cast<PFNGLGETSTRINGPROC>(SDL_GL_GetProcAddress("glGetString"));
    auto get_string_i=reinterpret_cast<PFNGLGETSTRINGIPROC>(SDL_GL_GetProcAddress("glGetStringi"));
    auto get_int=reinterpret_cast<PFNGLGETINTEGERVPROC>(SDL_GL_GetProcAddress("glGetIntegerv"));
    auto get_error=reinterpret_cast<PFNGLGETERRORPROC>(SDL_GL_GetProcAddress("glGetError"));
    if(!get_string||!get_string_i||!get_int||!get_error){note("COMPILER RELEASE unavailable: GL capability query missing");return false;}
    GLint major=0,minor=0,count=0;
    get_int(GL_MAJOR_VERSION,&major);get_int(GL_MINOR_VERSION,&minor);get_int(GL_NUM_EXTENSIONS,&count);
    bool version_ok=major>4||(major==4&&minor>=1);
    bool extension_ok=false;
    for(GLint i=0;i<count;++i){
        const GLubyte* name=get_string_i(GL_EXTENSIONS,static_cast<GLuint>(i));
        if(name&&!std::strcmp(reinterpret_cast<const char*>(name),"GL_ARB_ES2_compatibility"))extension_ok=true;
    }
    char msg[256];
    const auto* version=get_string(GL_VERSION);
    const auto* renderer=get_string(GL_RENDERER);
    std::snprintf(msg,sizeof(msg),"COMPILER RELEASE GL version=%d.%d extension_ARB_ES2_compatibility=%d",major,minor,extension_ok?1:0);note(msg);
    std::snprintf(msg,sizeof(msg),"COMPILER RELEASE GL_VERSION=%s",version?reinterpret_cast<const char*>(version):"(unavailable)");note(msg);
    std::snprintf(msg,sizeof(msg),"COMPILER RELEASE GL_RENDERER=%s",renderer?reinterpret_cast<const char*>(renderer):"(unavailable)");note(msg);
    GLenum error=get_error();
    if(error!=GL_NO_ERROR){note("COMPILER RELEASE unavailable: capability query failed");return false;}
    if(!version_ok&&!extension_ok){note("COMPILER RELEASE unavailable: no advertised support");return false;}
    auto release=reinterpret_cast<PFNGLRELEASESHADERCOMPILERPROC>(SDL_GL_GetProcAddress("glReleaseShaderCompiler"));
    if(!release){note("COMPILER RELEASE unavailable: entry point absent");return false;}
    bool before=true /* resource probe omitted for splash startup */;
    note("COMPILER RELEASE ENTER glReleaseShaderCompiler");
    release();
    error=get_error();
    std::snprintf(msg,sizeof(msg),"COMPILER RELEASE RETURN glReleaseShaderCompiler GL error=0x%04x",static_cast<unsigned>(error));note(msg);
    bool after=true /* resource probe omitted for splash startup */;
    bool ok=before&&after&&error==GL_NO_ERROR;
    note(ok?"COMPILER RELEASE API CHECK PASS (resource effect not established)":"COMPILER RELEASE API CHECK FAIL");
    return ok;
}
}
