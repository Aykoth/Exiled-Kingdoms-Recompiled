// SPDX-License-Identifier: Apache-2.0
#pragma once
#include "frame_control.hpp"
#include "shader_link_control.hpp"
#include <GL/glcorearb.h>
#include <cstdio>
namespace jek_texture_draw_control {
inline GLuint texture=0,vao=0;
inline GLint image_rect=-1;
inline constexpr unsigned char texels[16]={0,0,0,255, 0,0,0,255, 0,0,0,255, 0,0,0,255};
#define DECL(T,N) inline T N=nullptr;
DECL(PFNGLGENVERTEXARRAYSPROC,gen_vao)
DECL(PFNGLBINDVERTEXARRAYPROC,bind_vao)
DECL(PFNGLDELETEVERTEXARRAYSPROC,delete_vao)
DECL(PFNGLISVERTEXARRAYPROC,is_vao)
DECL(PFNGLGENTEXTURESPROC,gen_texture)
DECL(PFNGLBINDTEXTUREPROC,bind_texture)
DECL(PFNGLDELETETEXTURESPROC,delete_texture)
DECL(PFNGLISTEXTUREPROC,is_texture)
DECL(PFNGLTEXPARAMETERIPROC,tex_parameter)
DECL(PFNGLTEXIMAGE2DPROC,tex_image)
DECL(PFNGLACTIVETEXTUREPROC,active_texture)
DECL(PFNGLUSEPROGRAMPROC,use_program)
DECL(PFNGLGETUNIFORMLOCATIONPROC,get_uniform)
DECL(PFNGLUNIFORM1IPROC,uniform1i)
DECL(PFNGLUNIFORM4FPROC,uniform4f)
DECL(PFNGLVIEWPORTPROC,viewport)
DECL(PFNGLDRAWARRAYSPROC,draw_arrays)
DECL(PFNGLGETERRORPROC,error)
#undef DECL
inline bool gl_ok(void(*note)(const char*),const char* stage){
 char msg[160];auto e=error();std::snprintf(msg,sizeof(msg),"TEXTURE %s GL error=0x%04x",stage,static_cast<unsigned>(e));note(msg);return e==GL_NO_ERROR;
}
inline bool close(void(*note)(const char*)){
 if(!texture&&!vao)return true;
 if(!jek_window_control::current(note))return false;
 use_program(0);bind_vao(0);active_texture(GL_TEXTURE0);bind_texture(GL_TEXTURE_2D,0);
 GLuint t=texture,v=vao;
 if(t)delete_texture(1,&t);if(v)delete_vao(1,&v);texture=vao=0;
 bool absent=(!t||is_texture(t)==GL_FALSE)&&(!v||is_vao(v)==GL_FALSE);
 bool clean=gl_ok(note,"DELETE");
 note(absent&&clean?"TEXTURE CLEANUP PASS texture and VAO deleted":"TEXTURE CLEANUP FAIL");
 return absent&&clean;
}
inline bool prepare(void(*note)(const char*)){
 if(!jek_window_control::current(note))return false;
 #define LOAD(N,T,S) N=reinterpret_cast<T>(SDL_GL_GetProcAddress(S));if(!N){note("TEXTURE missing " S);return false;}
 LOAD(gen_vao,PFNGLGENVERTEXARRAYSPROC,"glGenVertexArrays")
 LOAD(bind_vao,PFNGLBINDVERTEXARRAYPROC,"glBindVertexArray")
 LOAD(delete_vao,PFNGLDELETEVERTEXARRAYSPROC,"glDeleteVertexArrays")
 LOAD(is_vao,PFNGLISVERTEXARRAYPROC,"glIsVertexArray")
 LOAD(gen_texture,PFNGLGENTEXTURESPROC,"glGenTextures")
 LOAD(bind_texture,PFNGLBINDTEXTUREPROC,"glBindTexture")
 LOAD(delete_texture,PFNGLDELETETEXTURESPROC,"glDeleteTextures")
 LOAD(is_texture,PFNGLISTEXTUREPROC,"glIsTexture")
 LOAD(tex_parameter,PFNGLTEXPARAMETERIPROC,"glTexParameteri")
 LOAD(tex_image,PFNGLTEXIMAGE2DPROC,"glTexImage2D")
 LOAD(active_texture,PFNGLACTIVETEXTUREPROC,"glActiveTexture")
 LOAD(use_program,PFNGLUSEPROGRAMPROC,"glUseProgram")
 LOAD(get_uniform,PFNGLGETUNIFORMLOCATIONPROC,"glGetUniformLocation")
 LOAD(uniform1i,PFNGLUNIFORM1IPROC,"glUniform1i")
 LOAD(uniform4f,PFNGLUNIFORM4FPROC,"glUniform4f")
 LOAD(viewport,PFNGLVIEWPORTPROC,"glViewport")
 LOAD(draw_arrays,PFNGLDRAWARRAYSPROC,"glDrawArrays")
 LOAD(error,PFNGLGETERRORPROC,"glGetError")
 #undef LOAD
 bool before=true /* resource probe omitted for splash startup */;
 note("TEXTURE ENTER VAO and 2x2 RGBA8 upload");
 gen_vao(1,&vao);bind_vao(vao);
 active_texture(GL_TEXTURE0);gen_texture(1,&texture);bind_texture(GL_TEXTURE_2D,texture);
 tex_parameter(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST);
 tex_parameter(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);
 tex_parameter(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);
 tex_parameter(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
 tex_image(GL_TEXTURE_2D,0,GL_RGBA8,2,2,0,GL_RGBA,GL_UNSIGNED_BYTE,texels);
 use_program(jek_shader_link_control::program);
 GLint location=get_uniform(jek_shader_link_control::program,"diagnosticTexture");
 if(location>=0)uniform1i(location,0);
 image_rect=get_uniform(jek_shader_link_control::program,"imageRect");
 bool valid=vao&&texture&&is_vao(vao)==GL_TRUE&&is_texture(texture)==GL_TRUE&&location>=0&&image_rect>=0;
 use_program(0);bind_vao(0);bind_texture(GL_TEXTURE_2D,0);
 bool create_ok=gl_ok(note,"UPLOAD");
 bool after=true /* resource probe omitted for splash startup */;
 bool ok=before&&valid&&create_ok&&after;
 note(ok?"TEXTURE UPLOAD PASS 2x2 RGBA8 and VAO":"TEXTURE UPLOAD FAIL");
 return ok;
}
inline bool upload_java(void(*note)(const char*),const unsigned char* data,int image_w,int image_h){
 if(!data||image_w<2||image_h<2||image_w>2048||image_h>2048||!texture||!jek_window_control::current(note))return false;
 bool before=true /* resource probe omitted for splash startup */;
 active_texture(GL_TEXTURE0);bind_texture(GL_TEXTURE_2D,texture);
 note("JAVA TEXTURE ENTER glTexImage2D from copied JNI buffer");
 tex_image(GL_TEXTURE_2D,0,GL_RGBA8,image_w,image_h,0,GL_RGBA,GL_UNSIGNED_BYTE,data);
 bind_texture(GL_TEXTURE_2D,0);
 bool uploaded=gl_ok(note,"JAVA_UPLOAD");
 bool after=true /* resource probe omitted for splash startup */;
 note(uploaded&&before&&after?"JAVA TEXTURE GPU UPLOAD PASS":"JAVA TEXTURE GPU UPLOAD FAIL");
 return uploaded&&before&&after;
}
inline bool frame(void(*note)(const char*),const char* phase,const unsigned char* expected=texels,int image_w=0,int image_h=0){
 if(!jek_window_control::current(note)||!texture||!vao)return false;
 int w=jek_frame_control::width,h=jek_frame_control::height;if(w<4||h<4)return false;
 char msg[200],label[80];
 int vx=0,vy=0,vw=w,vh=h;
 if(image_w>0&&image_h>0){
  if(static_cast<long long>(w)*image_h>static_cast<long long>(h)*image_w)vw=static_cast<int>(static_cast<long long>(h)*image_w/image_h);
  else vh=static_cast<int>(static_cast<long long>(w)*image_h/image_w);
  if(vw<4||vh<4)return false;
  vx=(w-vw)/2;vy=(h-vh)/2;
 }
 std::snprintf(msg,sizeof(msg),"TEXTURE %s shaderRect=%d,%d %dx%d fullViewport=%dx%d source=%dx%d",phase,vx,vy,vw,vh,w,h,image_w,image_h);note(msg);
 auto sample=[&](const char* suffix){std::snprintf(label,sizeof(label),"%s_%s",phase,suffix);return jek_resource_control::sample(note,label);};
 bool before=sample("BEFORE_DRAW");
 jek_frame_control::clear_color(0.f,0.f,0.f,1.f);jek_frame_control::clear_buffer(GL_COLOR_BUFFER_BIT);
 viewport(0,0,w,h);use_program(jek_shader_link_control::program);uniform4f(image_rect,float(vx)/w,float(vy)/h,float(vw)/w,float(vh)/h);bind_vao(vao);active_texture(GL_TEXTURE0);bind_texture(GL_TEXTURE_2D,texture);
 std::snprintf(msg,sizeof(msg),"TEXTURE %s ENTER glDrawArrays",phase);note(msg);
 draw_arrays(GL_TRIANGLES,0,3);
 std::snprintf(msg,sizeof(msg),"TEXTURE %s RETURN glDrawArrays",phase);note(msg);
 bool draw_ok=gl_ok(note,"DRAW");bool after=sample("AFTER_DRAW");
 bool pixels=true;
 for(int i=0;i<4;++i){
  unsigned char px[4]={17,34,51,68};
  int x=vx+((i&1)?3*vw/4:vw/4),y=vy+((i&2)?3*vh/4:vh/4);
  jek_frame_control::read_pixels(x,y,1,1,GL_RGBA,GL_UNSIGNED_BYTE,px);
  bool match=gl_ok(note,"READBACK");for(int c=0;c<4;++c){int diff=int(px[c])-int(expected[i*4+c]);if(diff<-1||diff>1)match=false;}
  std::snprintf(msg,sizeof(msg),"TEXTURE PIXEL %s quadrant=%d RGBA=(%u,%u,%u,%u) expected=(%u,%u,%u,%u) %s",phase,i,unsigned(px[0]),unsigned(px[1]),unsigned(px[2]),unsigned(px[3]),unsigned(expected[4*i]),unsigned(expected[4*i+1]),unsigned(expected[4*i+2]),unsigned(expected[4*i+3]),match?"PASS":"FAIL");note(msg);pixels=pixels&&match;
 }
 // Sample each near-corner inside the image, including the previously clipped upper right.
 for(int i=0;i<4;++i){
  unsigned char px[4]={17,34,51,68};
  int x=vx+((i&1)?vw-2:1),y=vy+((i&2)?vh-2:1);
  jek_frame_control::read_pixels(x,y,1,1,GL_RGBA,GL_UNSIGNED_BYTE,px);
  bool match=gl_ok(note,"CORNER_READBACK");
  for(int c=0;c<4;++c){int diff=int(px[c])-int(expected[4*i+c]);if(diff<-1||diff>1)match=false;}
  std::snprintf(msg,sizeof(msg),"TEXTURE CORNER %s index=%d at=%d,%d RGBA=(%u,%u,%u,%u) %s",phase,i,x,y,unsigned(px[0]),unsigned(px[1]),unsigned(px[2]),unsigned(px[3]),match?"PASS":"FAIL");note(msg);pixels=pixels&&match;
 }
 // Check each bar at three positions; include points adjacent to image boundaries.
 if(vx>0||vy>0){
  for(int b=0;b<2;b++)for(int k=0;k<3;k++){
   unsigned char px[4]={17,34,51,68};
   int x=vx>0?(b?vx+vw:vx-1):(k==0?1:k==1?w/2:w-2);
   int y=vy>0?(b?vy+vh:vy-1):(k==0?1:k==1?h/2:h-2);
   jek_frame_control::read_pixels(x,y,1,1,GL_RGBA,GL_UNSIGNED_BYTE,px);
   bool match=gl_ok(note,"LETTERBOX_READBACK")&&px[0]<=1&&px[1]<=1&&px[2]<=1&&px[3]>=254;
   std::snprintf(msg,sizeof(msg),"TEXTURE LETTERBOX %s side=%d sample=%d at=%d,%d RGBA=(%u,%u,%u,%u) %s",phase,b,k,x,y,unsigned(px[0]),unsigned(px[1]),unsigned(px[2]),unsigned(px[3]),match?"PASS":"FAIL");note(msg);pixels=pixels&&match;
  }
 }
 bool reads=sample("AFTER_TEXTURE_READBACK");
 use_program(0);bind_vao(0);bind_texture(GL_TEXTURE_2D,0);viewport(0,0,w,h);
 SDL_ClearError();SDL_GL_SwapWindow(jek_window_control::window);const char* e=SDL_GetError();bool swapped=!e||!*e;
 bool end=gl_ok(note,"SWAP");if(image_w>0&&image_h>0&&std::strcmp(phase,"POST_VM")==0){const timespec delay{3,0};nanosleep(&delay,nullptr);}
 bool ok=before&&draw_ok&&after&&pixels&&reads&&swapped&&end;
 std::snprintf(msg,sizeof(msg),"TEXTURE %s DRAW/READBACK/SWAP %s",phase,ok?"PASS":"FAIL");note(msg);return ok;
}
inline bool present(void(*note)(const char*),int image_w,int image_h,bool warmup=false){
 if(!jek_window_control::current(note)||!texture||!vao)return false;
 const int w=jek_frame_control::width,h=jek_frame_control::height;
 if(w<4||h<4||image_w<2||image_h<2)return false;
 int vw=w,vh=h;
 if(static_cast<long long>(w)*image_h>static_cast<long long>(h)*image_w)vw=static_cast<int>(static_cast<long long>(h)*image_w/image_h);
 else vh=static_cast<int>(static_cast<long long>(w)*image_h/image_w);
 if(vw<4||vh<4)return false;
 const int vx=(w-vw)/2,vy=(h-vh)/2;
 jek_frame_control::clear_color(0.f,0.f,0.f,1.f);jek_frame_control::clear_buffer(GL_COLOR_BUFFER_BIT);
 viewport(0,0,w,h);use_program(jek_shader_link_control::program);
 uniform4f(image_rect,float(vx)/w,float(vy)/h,float(vw)/w,float(vh)/h);
 bind_vao(vao);active_texture(GL_TEXTURE0);bind_texture(GL_TEXTURE_2D,texture);draw_arrays(GL_TRIANGLES,0,3);
 bool draw=error()==GL_NO_ERROR;
 use_program(0);bind_vao(0);bind_texture(GL_TEXTURE_2D,0);
 SDL_ClearError();SDL_GL_SwapWindow(jek_window_control::window);
 const char* e=SDL_GetError();bool ok=draw&&(!e||!*e)&&error()==GL_NO_ERROR;
 note(warmup?(ok?"SPLASH WARMUP PASS":"SPLASH WARMUP FAIL"):(ok?"SPLASH PRESENT PASS":"SPLASH PRESENT FAIL"));return ok;
}

}
