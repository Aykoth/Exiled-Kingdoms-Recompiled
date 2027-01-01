// SPDX-License-Identifier: GPL-3.0-or-later
// Before anything else starts: is the player's own copy of the game there, whole, and the edition this port is made for?
// If not, a full-screen message says what to do. The file is looked at again every two seconds, so the game starts by itself
// once the right file has arrived. The texts are pictures made by art/start-screens.py.
#pragma once
#include <sys/stat.h>
#include <cstdlib>
#include <cstring>
namespace jek_start_screen {
enum State{READY,MISSING,PARTIAL,OTHER};
inline const char* name(State s){return s==READY?"ready":s==MISSING?"missing":s==PARTIAL?"partial":"other";}
// The changes this port makes in memory fit only these classes: version 1.3.1210 from Steam, and 1.3.1175 from GOG.
struct Entry{const char* path;unsigned long crc,size,gog_crc,gog_size;};
inline constexpr Entry edition[]={
 {"net/fdgames/ek/ExiledKingdoms.class",0xd425b8e9UL,10018,0x116bab20UL,9957},
 {"net/fdgames/UI/P.class",0x646f05a0UL,34549,0x646f05a0UL,34549},
 {"net/fdgames/UI/x.class",0x785f0df9UL,13495,0x785f0df9UL,13495},
 {"net/fdgames/Render/GameLevelRenderer.class",0x16762f3eUL,23557,0xc9077218UL,23445}};
inline State look(const char* game){
 struct stat st{};
 if(stat(game,&st)!=0||!S_ISREG(st.st_mode))return MISSING;
 unzFile z=unzOpen64(game);        // needs the directory at the very end, so a file still being copied does not open
 if(!z)return PARTIAL;
 unsigned found=0;bool steam=true,gog=true;
 const int count=int(sizeof(edition)/sizeof(edition[0]));
 // One pass over the directory; unzLocateFile would walk it once for every name.
 int rc=unzGoToFirstFile(z);
 for(;rc==UNZ_OK&&found!=(1u<<count)-1;rc=unzGoToNextFile(z)){
  unz_file_info64 info{};char path[256]{};
  if(unzGetCurrentFileInfo64(z,&info,path,sizeof(path),nullptr,0,nullptr,0)!=UNZ_OK){unzClose(z);return PARTIAL;}
  for(int i=0;i<count;i++)if(!std::strcmp(path,edition[i].path)){found|=1u<<i;
   if(info.crc!=edition[i].crc||info.uncompressed_size!=edition[i].size)steam=false;
   if(info.crc!=edition[i].gog_crc||info.uncompressed_size!=edition[i].gog_size)gog=false;}
 }
 unzClose(z);
 if(rc!=UNZ_OK&&rc!=UNZ_END_OF_LIST_OF_FILE)return PARTIAL;
 return (steam||gog)&&found==(1u<<count)-1?READY:OTHER;
}
// RGBA, 1920x1080, bottom row first, as OpenGL wants it.
inline unsigned char* picture(const char* archive,State s){
 constexpr unsigned size=1920u*1080u*4u;char entry[32];std::snprintf(entry,sizeof(entry),"%s.rgba",name(s));
 unzFile z=unzOpen64(archive);if(!z)return nullptr;
 unsigned char* p=nullptr;
 if(unzLocateFile(z,entry,1)==UNZ_OK&&unzOpenCurrentFile(z)==UNZ_OK){
  p=static_cast<unsigned char*>(std::malloc(size));unsigned at=0;int n=1;
  while(p&&at<size&&(n=unzReadCurrentFile(z,p+at,size-at))>0)at+=unsigned(n);
  if(p&&at!=size){std::free(p);p=nullptr;}
  unzCloseCurrentFile(z);
 }
 unzClose(z);return p;
}
inline void quiet(const char*){}
inline void texture(const void* pixels,int w,int h,int filter){
 using namespace jek_texture_draw_control;
 bind_texture(GL_TEXTURE_2D,jek_texture_draw_control::texture);
 tex_parameter(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,filter);tex_parameter(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,filter);
 tex_image(GL_TEXTURE_2D,0,GL_RGBA8,w,h,0,GL_RGBA,GL_UNSIGNED_BYTE,pixels);bind_texture(GL_TEXTURE_2D,0);
}
// Shows the message until the file is right. False: nothing could be shown.
inline bool wait(void(*note)(const char*),void(*flush)(),const char* game,const char* archive,State s){
 bool shown=false;char msg[96];
 while(s!=READY){
  unsigned char* p=picture(archive,s);
  if(!p){note("GAME BOOT FAIL start screen picture");return false;}
  texture(p,1920,1080,GL_LINEAR);std::free(p);
  std::snprintf(msg,sizeof(msg),"SPLASH START SCREEN %s",name(s));note(msg);flush();
  State next=s;
  while(next==s){
   for(int i=0;i<120;i++){             // two seconds
    SDL_PumpEvents();
    if(!jek_texture_draw_control::present(&quiet,1920,1080)){note("GAME BOOT FAIL start screen draw");return false;}
    if(!shown){shown=true;std::remove(jek_window_control::starting_4k);}   // a picture is on the TV, so 4K works
   }
   next=look(game);
  }
  s=next;
 }
 texture(jek_texture_draw_control::texels,2,2,GL_NEAREST);
 note("SPLASH START SCREEN the game file has arrived");flush();return true;
}
}
