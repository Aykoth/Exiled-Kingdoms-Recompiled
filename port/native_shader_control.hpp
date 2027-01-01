// SPDX-License-Identifier: Apache-2.0
#pragma once
#define SDL_MAIN_HANDLED 1
#include <SDL.h>
#include <GL/glcorearb.h>
#include <cstdio>
namespace jek_shader_control {
inline SDL_Window* retained_window=nullptr;
inline SDL_GLContext retained_context=nullptr;
inline GLuint retained_program=0;
inline GLuint retained_vao=0,retained_texture=0;
// This is one application-owned pair, not a driver resource pool.
inline SDL_mutex* retained_mutex=nullptr;
inline SDL_cond* retained_condition=nullptr;
inline int sync_check(void (*note)(const char*),bool reuse,bool post=false) {
    if(!reuse){
        note("SYNC ENTER prepare ordinary SDL pair before JVM");
        retained_mutex=SDL_CreateMutex();
        if(!retained_mutex){note("SYNC FAIL SDL_CreateMutex");note(SDL_GetError());return 1;}
        retained_condition=SDL_CreateCond();
        if(!retained_condition){note("SYNC FAIL SDL_CreateCond");note(SDL_GetError());SDL_DestroyMutex(retained_mutex);retained_mutex=nullptr;return 1;}
        note("SYNC PASS prepared ordinary SDL pair before JVM");
    }
    if(!retained_mutex||!retained_condition){note("SYNC FAIL retained pair absent");return 1;}
    note(post?"SYNC ENTER retained pair after JVM":reuse?"SYNC ENTER retained pair during JVM":"SYNC ENTER retained pair before JVM");
    int rc=SDL_LockMutex(retained_mutex);
    if(!rc){rc=SDL_CondSignal(retained_condition);int unlock_rc=SDL_UnlockMutex(retained_mutex);if(!rc)rc=unlock_rc;}
    note(rc?"SYNC FAIL retained mutex/condition operation":"SYNC PASS retained mutex/condition operation");
    if(rc)note(SDL_GetError());
    return rc;
}
inline int fresh_check(void (*note)(const char*)) {
    note("SYNC ENTER one fresh SDL pair after rendering");
    SDL_mutex* m=SDL_CreateMutex();
    if(!m){note("SYNC FAIL fresh SDL_CreateMutex");note(SDL_GetError());return 1;}
    SDL_cond* c=SDL_CreateCond();
    if(!c){note("SYNC FAIL fresh SDL_CreateCond");note(SDL_GetError());SDL_DestroyMutex(m);return 1;}
    SDL_DestroyCond(c);SDL_DestroyMutex(m);
    note("SYNC PASS fresh SDL pair after rendering");
    return 0;
}
inline void close(void (*note)(const char*)) {
    note("RETAINED CONTEXT ENTER cleanup");
    if(retained_context&&SDL_GL_GetCurrentContext()==retained_context){
        auto use=reinterpret_cast<PFNGLUSEPROGRAMPROC>(SDL_GL_GetProcAddress("glUseProgram"));
        auto bindvao=reinterpret_cast<PFNGLBINDVERTEXARRAYPROC>(SDL_GL_GetProcAddress("glBindVertexArray"));
        auto bindtex=reinterpret_cast<PFNGLBINDTEXTUREPROC>(SDL_GL_GetProcAddress("glBindTexture"));
        auto delvao=reinterpret_cast<PFNGLDELETEVERTEXARRAYSPROC>(SDL_GL_GetProcAddress("glDeleteVertexArrays"));
        auto deltex=reinterpret_cast<PFNGLDELETETEXTURESPROC>(SDL_GL_GetProcAddress("glDeleteTextures"));
        note("PIPELINE RETAINED ENTER delete texture/VAO after JVM");
        if(use)use(0);
        if(bindvao)bindvao(0);
        if(bindtex)bindtex(GL_TEXTURE_2D,0);
        if(deltex&&retained_texture)deltex(1,&retained_texture);
        if(delvao&&retained_vao)delvao(1,&retained_vao);
        note("PIPELINE RETAINED RETURN delete texture/VAO after JVM");
    }
    retained_texture=retained_vao=0;
    if(retained_program&&retained_context){
        auto remove=reinterpret_cast<PFNGLDELETEPROGRAMPROC>(SDL_GL_GetProcAddress("glDeleteProgram"));
        note("SHADER RETAINED ENTER delete after JVM");
        if(remove&&SDL_GL_GetCurrentContext()==retained_context){remove(retained_program);note("SHADER RETAINED RETURN delete after JVM");}
        else note("SHADER RETAINED cleanup deferred to context destruction");
        retained_program=0;
    }
    if(retained_condition){SDL_DestroyCond(retained_condition);retained_condition=nullptr;}
    if(retained_mutex){SDL_DestroyMutex(retained_mutex);retained_mutex=nullptr;}
    note("SYNC RETURN retained pair cleanup");
    if(retained_context)SDL_GL_DeleteContext(retained_context);
    if(retained_window)SDL_DestroyWindow(retained_window);
    retained_context=nullptr;retained_window=nullptr;SDL_QuitSubSystem(SDL_INIT_VIDEO);
    note("RETAINED CONTEXT RETURN cleanup");
}
inline int run(void (*note)(const char*),float red,float green,float blue,bool reuse=false,bool post=false) {
    SDL_Window* window=retained_window; SDL_GLContext context=retained_context;
    GLuint vs=0,fs=0,program=0;
    if(!reuse){
    SDL_SetMainReady(); note("NATIVE CONTROL START SDL init");
    if(SDL_InitSubSystem(SDL_INIT_VIDEO)) {note(SDL_GetError());return 1;}
    auto cleanup=[&]{if(context)SDL_GL_DeleteContext(context);if(window)SDL_DestroyWindow(window);SDL_QuitSubSystem(SDL_INIT_VIDEO);};
    if(SDL_GL_SetAttribute(SDL_GL_CONTEXT_MAJOR_VERSION,3)||SDL_GL_SetAttribute(SDL_GL_CONTEXT_MINOR_VERSION,3)||SDL_GL_SetAttribute(SDL_GL_CONTEXT_PROFILE_MASK,SDL_GL_CONTEXT_PROFILE_CORE)||SDL_GL_SetAttribute(SDL_GL_RED_SIZE,8)||SDL_GL_SetAttribute(SDL_GL_GREEN_SIZE,8)||SDL_GL_SetAttribute(SDL_GL_BLUE_SIZE,8)||SDL_GL_SetAttribute(SDL_GL_ALPHA_SIZE,8)){note(SDL_GetError());cleanup();return 2;}
    window=SDL_CreateWindow("Native shader control",0,0,1920,1080,SDL_WINDOW_OPENGL|SDL_WINDOW_SHOWN);
    if(!window){note(SDL_GetError());cleanup();return 3;} context=SDL_GL_CreateContext(window);
    if(!context||SDL_GL_MakeCurrent(window,context)){note(SDL_GetError());cleanup();return 4;}
    retained_window=window;retained_context=context;
    note("NATIVE CONTROL PASS context");
    }else{
      if(!window||!context||SDL_GL_GetCurrentContext()!=context||SDL_GL_GetCurrentWindow()!=window){note("RETAINED CONTEXT FAIL ownership");return 4;}
      note("RETAINED CONTEXT PASS same current context and window");
    }
    if(sync_check(note,reuse,post))return 8;
    #define JEK_CONTROL_GL(T,N) auto N=reinterpret_cast<T>(SDL_GL_GetProcAddress(#N)); if(!N){note("NATIVE CONTROL missing " #N);return 5;}
    JEK_CONTROL_GL(PFNGLCREATESHADERPROC,glCreateShader)
    JEK_CONTROL_GL(PFNGLSHADERSOURCEPROC,glShaderSource)
    JEK_CONTROL_GL(PFNGLCOMPILESHADERPROC,glCompileShader)
    JEK_CONTROL_GL(PFNGLGETSHADERIVPROC,glGetShaderiv)
    JEK_CONTROL_GL(PFNGLDELETESHADERPROC,glDeleteShader)
    JEK_CONTROL_GL(PFNGLCREATEPROGRAMPROC,glCreateProgram)
    JEK_CONTROL_GL(PFNGLATTACHSHADERPROC,glAttachShader)
    JEK_CONTROL_GL(PFNGLLINKPROGRAMPROC,glLinkProgram)
    JEK_CONTROL_GL(PFNGLGETPROGRAMIVPROC,glGetProgramiv)
    JEK_CONTROL_GL(PFNGLDELETEPROGRAMPROC,glDeleteProgram)
    JEK_CONTROL_GL(PFNGLCLEARCOLORPROC,glClearColor)
    JEK_CONTROL_GL(PFNGLCLEARPROC,glClear)
    JEK_CONTROL_GL(PFNGLGETERRORPROC,glGetError)
    JEK_CONTROL_GL(PFNGLGETINTEGERVPROC,glGetIntegerv)
    JEK_CONTROL_GL(PFNGLGENVERTEXARRAYSPROC,glGenVertexArrays)
    JEK_CONTROL_GL(PFNGLBINDVERTEXARRAYPROC,glBindVertexArray)
    JEK_CONTROL_GL(PFNGLDELETEVERTEXARRAYSPROC,glDeleteVertexArrays)
    JEK_CONTROL_GL(PFNGLGENTEXTURESPROC,glGenTextures)
    JEK_CONTROL_GL(PFNGLBINDTEXTUREPROC,glBindTexture)
    JEK_CONTROL_GL(PFNGLTEXIMAGE2DPROC,glTexImage2D)
    JEK_CONTROL_GL(PFNGLTEXPARAMETERIPROC,glTexParameteri)
    JEK_CONTROL_GL(PFNGLDELETETEXTURESPROC,glDeleteTextures)
    JEK_CONTROL_GL(PFNGLUSEPROGRAMPROC,glUseProgram)
    JEK_CONTROL_GL(PFNGLDRAWARRAYSPROC,glDrawArrays)
    JEK_CONTROL_GL(PFNGLREADPIXELSPROC,glReadPixels)
    JEK_CONTROL_GL(PFNGLVIEWPORTPROC,glViewport)
    JEK_CONTROL_GL(PFNGLACTIVETEXTUREPROC,glActiveTexture)
    #undef JEK_CONTROL_GL
    const char* phase=post?"POST_VM":reuse?"DURING_VM":"PRE_VM";
    auto gl_error=[&](const char* operation){
      GLenum err=glGetError();char msg[160];
      std::snprintf(msg,sizeof(msg),"GL %s %s error=0x%04x",phase,operation,static_cast<unsigned>(err));note(msg);return err;
    };
    glClearColor(red,green,blue,1.0f);glClear(GL_COLOR_BUFFER_BIT);
    if(!post){SDL_GL_SwapWindow(window);note("NATIVE CONTROL PASS frame present");}
    else note("POST_VM CONTROL clear (not presented)");
    const GLenum frame_error=gl_error("after frame");
    const char* vert="#version 330 core\nvoid main(){vec2 p=vec2((gl_VertexID << 1)&2,gl_VertexID&2);gl_Position=vec4(p*2.0-1.0,0.0,1.0);}";
    const char* frag="#version 330 core\nuniform sampler2D generated;out vec4 c;void main(){c=texelFetch(generated,ivec2(0,0),0);}";
    auto compile=[&](GLenum kind,const char* source,const char* start,const char* end,GLuint& shader){
        const char* label=kind==GL_VERTEX_SHADER?"vertex":"fragment";
        char msg[160];
        auto step=[&](const char* op){std::snprintf(msg,sizeof(msg),"SHADER %s %s",label,op);note(msg);};
        auto value=[&](const char* op,unsigned v){std::snprintf(msg,sizeof(msg),"SHADER %s %s value=0x%x",label,op,v);note(msg);};
        step("ENTER glCreateShader");
        shader=glCreateShader(kind);
        value("RETURN glCreateShader",shader);
        if(!shader){step("FAIL zero shader handle");return false;}
        step("ENTER glShaderSource");
        glShaderSource(shader,1,&source,nullptr);
        step("RETURN glShaderSource");
        step("ENTER glGetError");
        GLenum error=glGetError();
        value("RETURN glGetError",error);
        if(error!=GL_NO_ERROR){step("FAIL GL error before compile");return false;}
        note(start);glCompileShader(shader);note(end);
        GLint ok=0;
        step("ENTER glGetShaderiv compile status");
        glGetShaderiv(shader,GL_COMPILE_STATUS,&ok);
        value("RETURN glGetShaderiv compile status",static_cast<unsigned>(ok));
        return ok==GL_TRUE;
    };
    bool ok=false;
    if(!reuse){
        note("SHADER RETAINED ENTER compile texture program before JVM");
        ok=compile(GL_VERTEX_SHADER,vert,"NATIVE CONTROL ENTER compile vertex","NATIVE CONTROL RETURN compile vertex",vs)&&compile(GL_FRAGMENT_SHADER,frag,"NATIVE CONTROL ENTER compile fragment","NATIVE CONTROL RETURN compile fragment",fs);
        if(ok){
            program=glCreateProgram();
            if(program){
                glAttachShader(program,vs);glAttachShader(program,fs);
                note("NATIVE CONTROL ENTER link");glLinkProgram(program);note("NATIVE CONTROL RETURN link");
                GLint linked=0;glGetProgramiv(program,GL_LINK_STATUS,&linked);ok=linked==GL_TRUE;
            }else ok=false;
        }
        if(vs)glDeleteShader(vs);
        if(fs)glDeleteShader(fs);
        if(glGetError()!=GL_NO_ERROR)ok=false;
        if(!ok){if(program)glDeleteProgram(program);note("SHADER RETAINED FAIL pre-VM compile or link");return 6;}
        retained_program=program;
        note("SHADER RETAINED PASS texture program linked before JVM");
    }
    program=retained_program;
    ok=program!=0;
    note(ok?"SHADER RETAINED PASS using pre-VM linked program":"SHADER RETAINED FAIL missing linked program");
    if(ok){
      GLuint& vao=retained_vao;GLuint& tex=retained_texture;
      const unsigned char pixel[4]={0,0,255,255};unsigned char actual[4]={17,34,51,68};
      note(post?"PIPELINE ENTER repeat draw after JVM":reuse?"PIPELINE ENTER repeat draw during JVM":"PIPELINE ENTER create and draw before JVM");
      if(!reuse){
      note("TEXTURE ENTER glGenVertexArrays");glGenVertexArrays(1,&vao);note("TEXTURE RETURN glGenVertexArrays");
      note("TEXTURE ENTER glBindVertexArray");glBindVertexArray(vao);note("TEXTURE RETURN glBindVertexArray");
      glActiveTexture(GL_TEXTURE0);
      note("TEXTURE ENTER glGenTextures");glGenTextures(1,&tex);note("TEXTURE RETURN glGenTextures");
      note("TEXTURE ENTER glBindTexture");glBindTexture(GL_TEXTURE_2D,tex);note("TEXTURE RETURN glBindTexture");
      glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST);
      glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);
      note("TEXTURE ENTER glTexImage2D");glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,1,1,0,GL_RGBA,GL_UNSIGNED_BYTE,pixel);note("TEXTURE RETURN glTexImage2D");
      note("TEXTURE ENTER glUseProgram");glUseProgram(program);note("TEXTURE RETURN glUseProgram");
      }else{
        GLint bound_program=0,bound_vao=0,bound_tex=0;
        note("PIPELINE ENTER query retained bindings");
        glGetIntegerv(GL_CURRENT_PROGRAM,&bound_program);glGetIntegerv(GL_VERTEX_ARRAY_BINDING,&bound_vao);glGetIntegerv(GL_TEXTURE_BINDING_2D,&bound_tex);
        if(static_cast<GLuint>(bound_program)!=program||static_cast<GLuint>(bound_vao)!=vao||static_cast<GLuint>(bound_tex)!=tex||glGetError()!=GL_NO_ERROR){
          note("PIPELINE FAIL retained binding mismatch");return 10;
        }
        note("PIPELINE PASS program, VAO and texture bindings retained");
      }
      int w=0,h=0;SDL_GL_GetDrawableSize(window,&w,&h);
      if(w<=0||h<=0||!vao||!tex){note("PIPELINE FAIL invalid drawable or object");return 6;}
      glViewport(0,0,w,h);
      const GLenum setup_error=gl_error("before draw");
      note("TEXTURE ENTER glDrawArrays");glDrawArrays(GL_TRIANGLES,0,3);note("TEXTURE RETURN glDrawArrays");
      const GLenum draw_error=gl_error("after draw");
      note("TEXTURE ENTER glReadPixels");glReadPixels(w/2,h/2,1,1,GL_RGBA,GL_UNSIGNED_BYTE,actual);note("TEXTURE RETURN glReadPixels");
      const GLenum read_error=gl_error("after readback");
      char pixel_msg[192];
      std::snprintf(pixel_msg,sizeof(pixel_msg),"PIXEL %s drawable=%dx%d RGBA=(%u,%u,%u,%u) expected=(0,0,255,255)",phase,w,h,static_cast<unsigned>(actual[0]),static_cast<unsigned>(actual[1]),static_cast<unsigned>(actual[2]),static_cast<unsigned>(actual[3]));note(pixel_msg);
      ok=vao&&tex&&w>0&&h>0&&actual[0]<=2&&actual[1]<=2&&actual[2]>=253&&frame_error==GL_NO_ERROR&&setup_error==GL_NO_ERROR&&draw_error==GL_NO_ERROR&&read_error==GL_NO_ERROR;
      note(ok?"TEXTURE PASS generated blue pixel readback":"TEXTURE FAIL generated blue pixel readback");
      if(ok&&reuse&&!post){SDL_GL_SwapWindow(window);note("TEXTURE PASS blue frame presented");SDL_Delay(1000);}
      if(ok&&!reuse)note("PIPELINE PASS pre-VM blue readback (not presented); bindings retained");
      if(ok&&post)note("PIPELINE PASS post-VM blue readback (not presented)");
    }
    if(glGetError()!=GL_NO_ERROR)ok=false;
    note(ok?"NATIVE CONTROL PASS retained program draw":"NATIVE CONTROL FAIL retained program draw");
    if(ok&&reuse&&!post){note("GRAPHICS PASS retained context rendering during JVM");if(fresh_check(note))return 9;}
    return ok?0:6;
}
}
