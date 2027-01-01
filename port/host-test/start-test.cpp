// Runs start_screen.hpp on Linux: start-test GAME ARCHIVE SHOT_PREFIX. Saves what is on the screen each time the message changes.
#include UNZIP
#include "../window_control.hpp"
#include "../frame_control.hpp"
#include "../shader_link_control.hpp"
#include "../texture_draw_control.hpp"
#include "../start_screen.hpp"
#include <vector>
#include <ctime>
extern "C"{int sceVideoOutOpen(int32_t,int32_t,int32_t,const void*){return -1;}int sceVideoOutClose(int32_t){return 0;}int sceVideoOutGetResolutionStatus(int32_t,JekResolutionStatus*){return -1;}int sceVideoOutWaitVblank(int32_t){return -1;}}
static const char* prefix;
static void note(const char* m){if(std::strstr(m,"START SCREEN")||std::strstr(m,"FAIL")||std::strstr(m,"GAME FILE"))std::printf("%s\n",m);std::fflush(stdout);}
static int n=0;
static void flush(){}
int main(int c,char** v){
 if(c<4)return 2;prefix=v[3];
 timespec a,b;clock_gettime(CLOCK_MONOTONIC,&a);auto s=jek_start_screen::look(v[1]);clock_gettime(CLOCK_MONOTONIC,&b);
 std::printf("look: %s in %.1f ms\n",jek_start_screen::name(s),(b.tv_sec-a.tv_sec)*1e3+(b.tv_nsec-a.tv_nsec)/1e6);
 if(!std::strcmp(v[3],"-"))return s;
 bool r=false;int w=std::getenv("JEK_4K")?3840:1920;
 if(!jek_window_control::open_sized(&note,r,w,w*9/16)||!jek_frame_control::prepare(&note)||!jek_shader_link_control::open(&note,r)||!jek_texture_draw_control::prepare(&note))return 3;
 // one still of each message, read back from the drawn frame
 for(auto t:{jek_start_screen::MISSING,jek_start_screen::PARTIAL,jek_start_screen::OTHER}){
  unsigned char* p=jek_start_screen::picture(v[2],t);if(!p)return 4;jek_start_screen::texture(p,1920,1080,GL_LINEAR);std::free(p);
  jek_texture_draw_control::present(&note,1920,1080);jek_texture_draw_control::present(&note,1920,1080);
  int W=jek_frame_control::width,H=jek_frame_control::height;std::vector<unsigned char> q(size_t(W)*H*4);jek_frame_control::read_pixels(0,0,W,H,GL_RGBA,GL_UNSIGNED_BYTE,q.data());
  char f[300];std::snprintf(f,sizeof(f),"%s%d.ppm",prefix,n++);FILE* o=std::fopen(f,"wb");std::fprintf(o,"P6 %d %d 255\n",W,H);for(int y=H-1;y>=0;y--)for(int x=0;x<W;x++)std::fwrite(&q[(size_t(y)*W+x)*4],1,3,o);std::fclose(o);
 }
 if(s!=jek_start_screen::READY&&!jek_start_screen::wait(&note,&flush,v[1],v[2],s))return 5;
 bool ok=jek_texture_draw_control::present(&note,1920,1080,true);std::printf("game may start, first frame %s\n",ok?"ok":"BAD");return ok?0:6;
}
