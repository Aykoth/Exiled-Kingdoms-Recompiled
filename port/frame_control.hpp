// SPDX-License-Identifier: Apache-2.0
#pragma once
#include "window_control.hpp"
#include <GL/glcorearb.h>
#include <cstdio>
#include <time.h>
namespace jek_frame_control {
inline PFNGLCLEARCOLORPROC clear_color=nullptr;
inline PFNGLCLEARPROC clear_buffer=nullptr;
inline PFNGLGETERRORPROC get_error=nullptr;
inline PFNGLREADPIXELSPROC read_pixels=nullptr;
inline int width=0,height=0;
inline bool prepare(void (*note)(const char*)){
    note("FRAME CONTROL ENTER resolve clear and readback functions");
    clear_color=reinterpret_cast<PFNGLCLEARCOLORPROC>(SDL_GL_GetProcAddress("glClearColor"));
    clear_buffer=reinterpret_cast<PFNGLCLEARPROC>(SDL_GL_GetProcAddress("glClear"));
    get_error=reinterpret_cast<PFNGLGETERRORPROC>(SDL_GL_GetProcAddress("glGetError"));
    read_pixels=reinterpret_cast<PFNGLREADPIXELSPROC>(SDL_GL_GetProcAddress("glReadPixels"));
    SDL_GL_GetDrawableSize(jek_window_control::window,&width,&height);
    char msg[100];std::snprintf(msg,sizeof(msg),"FRAME CONTROL drawable=%dx%d",width,height);note(msg);
    bool ok=clear_color&&clear_buffer&&get_error&&read_pixels&&width>0&&height>0;
    note(ok?"FRAME CONTROL PASS resolve clear and readback functions":"FRAME CONTROL FAIL resolve clear and readback functions");
    return ok;
}
inline bool frame(void (*note)(const char*),const char* phase,float r,float g,float b){
    char msg[192],resource_phase[80];
    auto record=[&](const char* what){std::snprintf(msg,sizeof(msg),"FRAME %s %s",phase,what);note(msg);};
    auto check=[&](const char* where){GLenum error=get_error();std::snprintf(msg,sizeof(msg),"FRAME %s %s GL error=0x%04x",phase,where,static_cast<unsigned>(error));note(msg);return error==GL_NO_ERROR;};
    auto sample=[&](const char* where){std::snprintf(resource_phase,sizeof(resource_phase),"%s_%s",phase,where);return jek_resource_control::sample(note,resource_phase);};
    if(!clear_color||!clear_buffer||!get_error||!read_pixels||width<=0||height<=0||!jek_window_control::current(note)){record("FAIL missing functions or context");return false;}
    bool before=sample("BEFORE_CLEAR");
    bool initial=check("before clear");
    record("ENTER glClearColor/glClear");
    clear_color(r,g,b,1.f);
    clear_buffer(GL_COLOR_BUFFER_BIT);
    record("RETURN glClearColor/glClear");
    bool clear_ok=check("after clear");
    bool between=sample("AFTER_CLEAR");
    unsigned char pixel[4]={17,34,51,68};
    const int expected[4]={static_cast<int>(r*255.f+0.5f),static_cast<int>(g*255.f+0.5f),static_cast<int>(b*255.f+0.5f),255};
    record("ENTER glReadPixels 1x1 RGBA");
    read_pixels(width/2,height/2,1,1,GL_RGBA,GL_UNSIGNED_BYTE,pixel);
    record("RETURN glReadPixels");
    bool read_ok=check("after readback");
    bool match=true;for(int i=0;i<4;++i){const int diff=static_cast<int>(pixel[i])-expected[i];if(diff < -1||diff > 1)match=false;}
    std::snprintf(msg,sizeof(msg),"PIXEL %s drawable=%dx%d RGBA=(%u,%u,%u,%u) expected=(%d,%d,%d,%d) tolerance=1 %s",phase,width,height,static_cast<unsigned>(pixel[0]),static_cast<unsigned>(pixel[1]),static_cast<unsigned>(pixel[2]),static_cast<unsigned>(pixel[3]),expected[0],expected[1],expected[2],expected[3],read_ok&&match?"PASS":"FAIL");note(msg);
    bool after_read=sample("AFTER_READBACK");
    record("ENTER SDL_GL_SwapWindow");
    SDL_ClearError();
    SDL_GL_SwapWindow(jek_window_control::window);
    record("RETURN SDL_GL_SwapWindow");
    const char* error=SDL_GetError();
    bool swap_ok=!error||!*error;
    if(!swap_ok){record("SDL swap reported error");note(error);}
    bool end=check("after swap");
    bool ok=before&&initial&&clear_ok&&between&&read_ok&&match&&after_read&&swap_ok&&end;
    record(ok?"CLEAR/READBACK/SWAP CHECK PASS":"CLEAR/READBACK/SWAP CHECK FAIL");
    
    return ok;
}
}
