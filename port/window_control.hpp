// SPDX-License-Identifier: Apache-2.0
#pragma once
#define SDL_MAIN_HANDLED 1
#include <SDL.h>
#include <cstdio>
#include <cstdint>
#include <cstring>
#include <sys/stat.h>
#include "resource_control.hpp"
namespace jek_window_control {
inline SDL_Window* window=nullptr;
inline SDL_GLContext context=nullptr;
inline bool video_initialized=false;
inline void close(void (*note)(const char*)){
    note("WINDOW CONTROL ENTER cleanup");
    if(context){note("CONTEXT CONTROL ENTER SDL_GL_DeleteContext");SDL_GL_DeleteContext(context);context=nullptr;note("CONTEXT CONTROL RETURN SDL_GL_DeleteContext");}
    if(window){SDL_DestroyWindow(window);window=nullptr;}
    if(video_initialized){SDL_QuitSubSystem(SDL_INIT_VIDEO);video_initialized=false;}
    note("WINDOW CONTROL RETURN cleanup");
}
inline bool current(void (*note)(const char*)){
    bool ok=window&&context&&SDL_GL_GetCurrentContext()==context&&SDL_GL_GetCurrentWindow()==window;
    note(ok?"CONTEXT CONTROL PASS ownership":"CONTEXT CONTROL FAIL ownership");return ok;
}
inline bool open_sized(void (*note)(const char*),bool& resources_ok,int w,int h){
    char mode[24];std::snprintf(mode,sizeof(mode),"%dx%d",w,h);SDL_SetHint("SDL_PS5_DISPLAY_MODE",mode);
    resources_ok=true /* resource probe omitted for splash startup */;
    SDL_SetMainReady();
    note("WINDOW CONTROL ENTER SDL_InitSubSystem VIDEO");
    if(SDL_InitSubSystem(SDL_INIT_VIDEO)!=0){note(SDL_GetError());note("WINDOW CONTROL FAIL SDL video init");return false;}
    video_initialized=true;
    note("WINDOW CONTROL RETURN SDL video init");
    bool after_video=true /* resource probe omitted for splash startup */;
    resources_ok=resources_ok&&after_video;
    note("CONTEXT CONTROL ENTER set GL 3.3 core attributes");
    if(SDL_GL_SetAttribute(SDL_GL_CONTEXT_MAJOR_VERSION,3)||SDL_GL_SetAttribute(SDL_GL_CONTEXT_MINOR_VERSION,3)||SDL_GL_SetAttribute(SDL_GL_CONTEXT_PROFILE_MASK,SDL_GL_CONTEXT_PROFILE_CORE)||SDL_GL_SetAttribute(SDL_GL_RED_SIZE,8)||SDL_GL_SetAttribute(SDL_GL_GREEN_SIZE,8)||SDL_GL_SetAttribute(SDL_GL_BLUE_SIZE,8)||SDL_GL_SetAttribute(SDL_GL_ALPHA_SIZE,8)){
        note(SDL_GetError());note("CONTEXT CONTROL FAIL attributes");close(note);return false;
    }
    note("CONTEXT CONTROL RETURN attributes");
    note("WINDOW CONTROL ENTER SDL_CreateWindow (OpenGL flag)");
    window=SDL_CreateWindow("Java17 GL context control",0,0,w,h,SDL_WINDOW_OPENGL|SDL_WINDOW_SHOWN);
    if(!window){note(SDL_GetError());note("WINDOW CONTROL FAIL window creation");close(note);return false;}
    const Uint32 flags=SDL_GetWindowFlags(window);
    const bool no_context=(SDL_GL_GetCurrentContext()==nullptr);
    char message[160];std::snprintf(message,sizeof(message),"WINDOW CONTROL RETURN window flags=0x%08x current_GL_context=%s",static_cast<unsigned>(flags),no_context?"absent":"present");note(message);
    if(!(flags&SDL_WINDOW_OPENGL)||!no_context){note("CONTEXT CONTROL FAIL unexpected window flags or existing context");close(note);return false;}
    bool after_window=true /* resource probe omitted for splash startup */;
    resources_ok=resources_ok&&after_window;
    note("CONTEXT CONTROL ENTER SDL_GL_CreateContext");
    context=SDL_GL_CreateContext(window);
    if(!context){note(SDL_GetError());note("CONTEXT CONTROL FAIL context creation");close(note);return false;}
    note("CONTEXT CONTROL RETURN context creation");
    note("CONTEXT CONTROL ENTER SDL_GL_MakeCurrent");
    if(SDL_GL_MakeCurrent(window,context)!=0){note(SDL_GetError());note("CONTEXT CONTROL FAIL make current");close(note);return false;}
    note("CONTEXT CONTROL RETURN make current");
    if(SDL_GL_GetCurrentContext()!=context||SDL_GL_GetCurrentWindow()!=window){note("CONTEXT CONTROL FAIL ownership");close(note);return false;}
    note("CONTEXT CONTROL PASS current context retained; no shaders or drawing");
    return true;
}
// 1080p unless the player chose 4K in the Display window. The console answers 3840x2160 with a 1080p TV as
// well, so the game cannot choose by itself. The console scales either size to any TV.
// These two files are shared with JekDisplay.java. They lie in the save folder, which HelloLts makes.
inline constexpr const char* use_4k="/data/ek-java/user/ps5-use-4k";           // the player's choice
inline constexpr const char* starting_4k="/data/ek-java/user/ps5-4k-starting"; // still there: the last 4K start showed no picture
inline bool exists(const char* path){struct stat st{};return stat(path,&st)==0;}
inline bool open(void (*note)(const char*),bool& resources_ok){
    if(exists(starting_4k)){
        std::remove(starting_4k);std::remove(use_4k);note("SPLASH OUTPUT the last 4K start showed no picture; back to 1080p");
    }else if(exists(use_4k)){
        if(FILE* f=std::fopen(starting_4k,"wb"))std::fclose(f);
        if(open_sized(note,resources_ok,3840,2160)){
            int w=0,h=0;SDL_GL_GetDrawableSize(window,&w,&h);
            if(w==3840&&h==2160){note("SPLASH OUTPUT 3840x2160 chosen by the player");return true;}
            close(note);
        }
        std::remove(starting_4k);note("SPLASH OUTPUT 4K refused; using 1080p");
    }
    const bool ok=open_sized(note,resources_ok,1920,1080);
    if(ok)note("SPLASH OUTPUT 1920x1080");
    return ok;
}
}
