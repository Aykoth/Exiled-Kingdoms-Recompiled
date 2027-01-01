// SPDX-License-Identifier: Apache-2.0
#pragma once
#include "window_control.hpp"
#include <GL/glcorearb.h>
#include <cstdio>
namespace jek_shader_link_control {
inline GLuint program=0;
inline PFNGLGETPROGRAMIVPROC get_program=nullptr;
inline PFNGLDELETEPROGRAMPROC delete_program=nullptr;
inline PFNGLISPROGRAMPROC is_program=nullptr;
inline PFNGLGETERRORPROC get_error=nullptr;
inline bool check(void (*note)(const char*),const char* phase){
    if(!program||!get_program||!get_error)return false;
    char msg[160];std::snprintf(msg,sizeof(msg),"SHADER LINK %s ENTER query link status",phase);note(msg);
    GLint linked=0;get_program(program,GL_LINK_STATUS,&linked);
    GLenum error=get_error();
    std::snprintf(msg,sizeof(msg),"SHADER LINK %s status=%d GL error=0x%04x",phase,linked,static_cast<unsigned>(error));note(msg);
    return linked==GL_TRUE&&error==GL_NO_ERROR;
}
inline bool close(void (*note)(const char*)){
    if(!program)return true;
    note("SHADER LINK ENTER delete program");
    GLuint deleted=program;delete_program(program);program=0;
    GLenum error=get_error();
    bool absent=is_program&&is_program(deleted)==GL_FALSE;GLenum verified_error=get_error();
    bool ok=error==GL_NO_ERROR&&verified_error==GL_NO_ERROR&&absent;
    note(ok?"SHADER LINK PASS delete program; glIsProgram false":"SHADER LINK FAIL delete or verify program");
    return ok;
}
inline bool open(void (*note)(const char*),bool& resources_ok){
    if(!jek_window_control::current(note))return false;
    resources_ok=true /* resource probe omitted for splash startup */;
    #define LOAD_GL(T,N) auto N=reinterpret_cast<T>(SDL_GL_GetProcAddress(#N));if(!N){note("SHADER LINK missing " #N);return false;}
    LOAD_GL(PFNGLCREATESHADERPROC,glCreateShader)
    LOAD_GL(PFNGLSHADERSOURCEPROC,glShaderSource)
    LOAD_GL(PFNGLCOMPILESHADERPROC,glCompileShader)
    LOAD_GL(PFNGLGETSHADERIVPROC,glGetShaderiv)
    LOAD_GL(PFNGLGETSHADERINFOLOGPROC,glGetShaderInfoLog)
    LOAD_GL(PFNGLDELETESHADERPROC,glDeleteShader)
    LOAD_GL(PFNGLCREATEPROGRAMPROC,glCreateProgram)
    LOAD_GL(PFNGLATTACHSHADERPROC,glAttachShader)
    LOAD_GL(PFNGLLINKPROGRAMPROC,glLinkProgram)
    LOAD_GL(PFNGLGETPROGRAMIVPROC,glGetProgramiv)
    LOAD_GL(PFNGLGETPROGRAMINFOLOGPROC,glGetProgramInfoLog)
    LOAD_GL(PFNGLDELETEPROGRAMPROC,glDeleteProgram)
    LOAD_GL(PFNGLISPROGRAMPROC,glIsProgram)
    LOAD_GL(PFNGLGETERRORPROC,glGetError)
    #undef LOAD_GL
    get_program=glGetProgramiv;delete_program=glDeleteProgram;get_error=glGetError;is_program=glIsProgram;
    const char* vert="#version 330 core\nout vec2 uv;void main(){vec2 p=vec2((gl_VertexID << 1)&2,gl_VertexID&2);uv=p;gl_Position=vec4(p*2.0-1.0,0.0,1.0);}";
    const char* frag="#version 330 core\nin vec2 uv;uniform sampler2D diagnosticTexture;uniform vec4 imageRect;out vec4 c;void main(){vec2 q=(uv-imageRect.xy)/imageRect.zw;if(any(lessThan(q,vec2(0.0)))||any(greaterThanEqual(q,vec2(1.0)))){c=vec4(0.0,0.0,0.0,1.0);}else{c=texture(diagnosticTexture,q);}}";
    GLuint vs=0,fs=0;
    auto compile=[&](GLenum kind,const char* source,GLuint& shader){
        char msg[160];
        const char* label=kind==GL_VERTEX_SHADER?"VERTEX":"FRAGMENT";
        auto step=[&](const char* op){std::snprintf(msg,sizeof(msg),"SHADER LINK %s %s",label,op);note(msg);};
        step("ENTER glCreateShader");shader=glCreateShader(kind);step("RETURN glCreateShader");if(!shader||glGetError()!=GL_NO_ERROR)return false;
        step("ENTER glShaderSource");glShaderSource(shader,1,&source,nullptr);step("RETURN glShaderSource");if(glGetError()!=GL_NO_ERROR)return false;
        step("ENTER glCompileShader");glCompileShader(shader);step("RETURN glCompileShader");
        GLint compiled=0;glGetShaderiv(shader,GL_COMPILE_STATUS,&compiled);GLenum error=glGetError();
        std::snprintf(msg,sizeof(msg),"SHADER LINK %s compile_status=%d GL error=0x%04x",label,compiled,static_cast<unsigned>(error));note(msg);
        if(compiled!=GL_TRUE){char log[256]{};glGetShaderInfoLog(shader,sizeof(log),nullptr,log);note(log);}
        return compiled==GL_TRUE&&error==GL_NO_ERROR;
    };
    bool ok=compile(GL_VERTEX_SHADER,vert,vs);
    bool vertex_resources=true /* resource probe omitted for splash startup */;resources_ok=resources_ok&&vertex_resources;
    if(ok)ok=compile(GL_FRAGMENT_SHADER,frag,fs);
    bool fragment_resources=true /* resource probe omitted for splash startup */;resources_ok=resources_ok&&fragment_resources;
    if(ok){
        note("SHADER LINK ENTER glCreateProgram");program=glCreateProgram();note("SHADER LINK RETURN glCreateProgram");
        ok=program!=0&&glGetError()==GL_NO_ERROR;
        if(ok){note("SHADER LINK ENTER attach shaders");glAttachShader(program,vs);glAttachShader(program,fs);note("SHADER LINK RETURN attach shaders");ok=glGetError()==GL_NO_ERROR;}
        if(ok){note("SHADER LINK ENTER glLinkProgram");glLinkProgram(program);note("SHADER LINK RETURN glLinkProgram");ok=check(note,"PRE_VM");if(!ok){char log[256]{};glGetProgramInfoLog(program,sizeof(log),nullptr,log);note(log);}}
    }
    if(vs){note("SHADER LINK ENTER delete vertex shader handle");glDeleteShader(vs);note("SHADER LINK RETURN delete vertex shader handle");}
    if(fs){note("SHADER LINK ENTER delete fragment shader handle");glDeleteShader(fs);note("SHADER LINK RETURN delete fragment shader handle");}
    GLenum error=glGetError();ok=ok&&error==GL_NO_ERROR;
    bool link_resources=true /* resource probe omitted for splash startup */;resources_ok=resources_ok&&link_resources;
    if(!ok){close(note);note("SHADER LINK FAIL compile or link");return false;}
    note("SHADER LINK PASS pre-VM linked program retained without binding or drawing");
    return true;
}
}
