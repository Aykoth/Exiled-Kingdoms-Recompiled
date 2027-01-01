// Host only: writes the pictures and the parts of them that are drawn, or puts enhanced ones in their place. For making samples.
#ifdef JEK_ART_SAMPLE
#include <map>
#include <set>
#include <array>
#include <string>
#include <cstdio>
#include <unistd.h>
namespace art_sample{
struct Pic{std::string name;int w,h;};
std::map<GLuint,Pic> pics;std::set<std::string> lines;
bool upload(GLenum t,int w,int h,GLenum f,GLenum ty,const void* from){
    const char* dump=std::getenv("JEK_ART_DUMP");const char* use=std::getenv("JEK_ART_USE");
    if((!dump&&!use)||t!=GL_TEXTURE_2D||ty!=GL_UNSIGNED_BYTE||(f!=GL_RGBA&&f!=GL_RGB))return false;
    const int n=f==GL_RGBA?4:3;const auto* p=static_cast<const unsigned char*>(from);
    const size_t row=n==4?static_cast<size_t>(w)*4:(static_cast<size_t>(w)*3+3)/4*4;
    unsigned long long k=1469598103934665603ull;for(int y=0;y<h;y++)for(int x=0;x<w*n;x++){k^=p[static_cast<size_t>(y)*row+static_cast<size_t>(x)];k*=1099511628211ull;}
    char name[80];std::snprintf(name,sizeof name,"%016llx_%dx%d_%d",k,w,h,n);
    GLint id=0;JEK_GL(PFNGLGETINTEGERVPROC,"glGetIntegerv")(GL_TEXTURE_BINDING_2D,&id);pics[static_cast<GLuint>(id)]={name,w,h};
    if(dump){std::string q=std::string(dump)+"/"+name+".raw";if(FILE* o=std::fopen(q.c_str(),"wb")){for(int y=0;y<h;y++)std::fwrite(p+static_cast<size_t>(y)*row,1,static_cast<size_t>(w*n),o);std::fclose(o);}}
    if(use){std::string q=std::string(use)+"/"+name+".rgba";if(FILE* i=std::fopen(q.c_str(),"rb")){
        int s=0;if(std::fread(&s,4,1,i)!=1||s<2||s>4){std::fclose(i);return false;}
        std::vector<unsigned char> d(static_cast<size_t>(w)*static_cast<size_t>(h)*4*static_cast<size_t>(s*s));const bool ok=std::fread(d.data(),1,d.size(),i)==d.size();std::fclose(i);
        if(ok){JEK_GL(PFNGLTEXIMAGE2DPROC,"glTexImage2D")(t,0,GL_RGBA,w*s,h*s,0,GL_RGBA,GL_UNSIGNED_BYTE,d.data());return true;}}}
    return false;
}
void used(const float* v,const jint* tex,const jint* end,int runs){
    const char* dump=std::getenv("JEK_ART_DUMP");if(!dump||access((std::string(dump)+"/go").c_str(),F_OK)!=0)return;
    std::string q=std::string(dump)+"/used.txt";int at=0;
    for(int r=0;r<runs;r++){auto i=pics.find(static_cast<GLuint>(tex[r]));
        for(;at<end[r];at+=20)if(i!=pics.end()){
            float u0=2,v0=2,u1=-1,v1=-1;for(int c=0;c<4;c++){u0=std::min(u0,v[at+c*5+3]);u1=std::max(u1,v[at+c*5+3]);v0=std::min(v0,v[at+c*5+4]);v1=std::max(v1,v[at+c*5+4]);}
            char l[160];std::snprintf(l,sizeof l,"%s %.0f %.0f %.0f %.0f",i->second.name.c_str(),u0*i->second.w,v0*i->second.h,u1*i->second.w,v1*i->second.h);
            if(lines.insert(l).second)if(FILE* o=std::fopen(q.c_str(),"a")){std::fprintf(o,"%s\n",l);std::fclose(o);}}
        at=end[r];}
}
}
#endif
