// 065: enhanced art. The pack (made by setup/artwork.py) holds pages of compressed pieces, found by the pixels of the original picture.
// The game keeps its own pictures and sizes. A sprite is drawn from the pages once they are here and from the original until then,
// so a missing or refused page costs nothing but sharpness. Pages live in a few big textures that are made once and used again.
#ifdef _WIN32
// Names are UTF-8 here but not in fopen, and long has only 32 bits.
inline std::FILE* open_file(const char* name){wchar_t w[1024];size_t n=0;
    for(const unsigned char* p=reinterpret_cast<const unsigned char*>(name);*p&&n<1020;){
        unsigned c=*p++;int more=c>=0xF0?3:c>=0xE0?2:c>=0xC0?1:0;c&=more==3?7u:more==2?15u:more==1?31u:127u;
        while(more-->0&&*p)c=c<<6|(*p++&63u);
        if(c>0xFFFF){c-=0x10000;w[n++]=static_cast<wchar_t>(0xD800+(c>>10));c=0xDC00+(c&0x3FF);}
        w[n++]=static_cast<wchar_t>(c);}
    w[n]=0;return _wfopen(w,L"rb");}
inline int go_to(std::FILE* f,long long at,int from){return _fseeki64(f,at,from);}
inline long long position(std::FILE* f){return _ftelli64(f);}
#else
inline std::FILE* open_file(const char* name){return std::fopen(name,"rb");}
inline int go_to(std::FILE* f,long long at,int from){return std::fseek(f,static_cast<long>(at),from);}
inline long long position(std::FILE* f){return std::ftell(f);}
#endif
namespace hd {
constexpr int ARRAYS=4,PIXELS=2048,EARLY=3,READERS=3,WAITING=4;
struct Sheet{uint64_t key;uint16_t w,h;uint32_t first,count,unused;};
struct Rect{uint16_t x0,y0,x1,y1,page,x,y,unused;};
static_assert(sizeof(Sheet)==24&&sizeof(Rect)==16);
struct Slot{int page=-1;uint32_t used=0;};
struct Loaded{int page;std::vector<unsigned char> bytes;};
std::vector<Sheet> sheets;std::vector<Rect> rects;
std::unordered_map<uint64_t,int> by_key;std::unordered_map<GLuint,int> by_texture;
std::vector<int> where;std::vector<unsigned char> asked;      // per page: slot or -1; already on its way
std::vector<Slot> slots;GLuint array[ARRAYS]={};int arrays=0,layers=32,limit=ARRAYS;
bool present=false,enabled=true,failed=false;uint32_t frame=1;int side=PIXELS,skip=0;long long base=0;
std::string path;int loaded=0,dropped=0;
std::mutex lock;std::deque<int> todo;std::deque<Loaded> done;std::vector<std::vector<unsigned char>> spare;SDL_sem* wake=nullptr;
size_t level_bytes(int level){const size_t s=static_cast<size_t>(PIXELS>>level);return s*s;}
size_t page_bytes(){return level_bytes(skip)+level_bytes(skip+1);}
int working=0;                                                   // pages being read or waiting for their upload (lock)
/** One picture of a page to RGBA. 070: the PS5 driver has no BC7, so Mesa unpacked every page on the drawing thread and also
 *  kept the packed bytes of whole blocks; at 4K the third block no longer fitted in the memory and the game crashed.
 *  bc7.c writes mode 6 only: seven bits per colour value and one shared bit, sixteen steps. */
void unpack(const unsigned char* from,int size,unsigned char* to){
    static const int W[16]={0,4,9,13,17,21,26,30,34,38,43,47,51,55,60,64};
    const size_t row=static_cast<size_t>(size)*4;
    for(int y=0;y<size;y+=4)for(int x=0;x<size;x+=4,from+=16){
        uint64_t a,b;std::memcpy(&a,from,8);std::memcpy(&b,from+8,8);unsigned char* o=to+row*static_cast<size_t>(y)+4*static_cast<size_t>(x);
        if((a&127)!=64||(a==64&&b==0)){for(int j=0;j<4;j++)std::memset(o+row*static_cast<size_t>(j),0,16);continue;}
        const int p0=static_cast<int>(a>>63),p1=static_cast<int>(b&1);int e0[4],e1[4];uint32_t step[16];
        for(int c=0;c<4;c++){e0[c]=static_cast<int>(a>>(7+14*c)&127)*2+p0;e1[c]=static_cast<int>(a>>(14+14*c)&127)*2+p1;}
        for(int i=0;i<16;i++){uint32_t v=0;for(int c=0;c<4;c++)v|=static_cast<uint32_t>(((64-W[i])*e0[c]+W[i]*e1[c]+32)>>6)<<(8*c);step[i]=v;}
        b>>=1;uint32_t line[4];
        for(int j=0;j<4;j++){for(int i=0;i<4;i++){const int bits=i+j?4:3;line[i]=step[b&((1u<<bits)-1)];b>>=bits;}std::memcpy(o+row*static_cast<size_t>(j),line,16);}
    }
}

int SDLCALL reader(void*){
    std::FILE* f=open_file(path.c_str());std::vector<unsigned char> packed(page_bytes());
    for(;;){
        SDL_SemWait(wake);int page=-1;std::vector<unsigned char> b;
        for(;;SDL_Delay(2)){std::lock_guard<std::mutex> g(lock);if(todo.empty())break;if(working>=WAITING)continue; // bounded memory
            page=todo.front();todo.pop_front();++working;if(!spare.empty()){b=std::move(spare.back());spare.pop_back();}break;}
        if(page<0)continue;
        const long long at=base+static_cast<long long>(page)*static_cast<long long>(level_bytes(0)+level_bytes(1)+level_bytes(2))+(skip?static_cast<long long>(level_bytes(0)):0);
        if(!f||go_to(f,at,SEEK_SET)!=0||std::fread(packed.data(),1,packed.size(),f)!=packed.size())b.clear();
        else{b.resize(page_bytes()*4);unpack(packed.data(),side,b.data());unpack(packed.data()+level_bytes(skip),side/2,b.data()+level_bytes(skip)*4);}
        std::lock_guard<std::mutex> g(lock);done.push_back({page,std::move(b)});
    }
}
/** Reads the list of the pack. False when there is none or it is not usable. */
bool open(const char* name,int scale){
    if(present)return true;
    std::FILE* f=open_file(name);if(!f)return false;
    unsigned char head[32];uint32_t n[5];bool ok=std::fread(head,1,32,f)==32&&std::memcmp(head,"JEKHD001",8)==0;
    if(ok){std::memcpy(n,head+8,20);ok=n[0]<5000&&n[1]<400000&&n[2]<65535&&n[3]==PIXELS;}
    if(ok){sheets.resize(n[0]);rects.resize(n[1]);
        ok=std::fread(sheets.data(),sizeof(Sheet),n[0],f)==n[0]&&std::fread(rects.data(),sizeof(Rect),n[1],f)==n[1];
        for(const Sheet& s:sheets)ok=ok&&s.first<=n[1]&&s.count<=n[1]-s.first;
        for(const Rect& r:rects)ok=ok&&r.page<n[2]&&r.x0<r.x1&&r.y0<r.y1;}
    if(ok){go_to(f,0,SEEK_END);ok=position(f)>=static_cast<long long>(n[4]+static_cast<long long>(n[2])*static_cast<long long>(level_bytes(0)+level_bytes(1)+level_bytes(2)));}
    std::fclose(f);if(!ok){sheets.clear();rects.clear();return false;}
    skip=scale>1?0:1;side=PIXELS>>skip;base=n[4];path=name;where.assign(n[2],-1);asked.assign(n[2],0);
    for(size_t i=0;i<sheets.size();i++)by_key[sheets[i].key]=static_cast<int>(i);
    if(!skip)limit=EARLY;                                        // at 4K a block takes 671 MB of graphics memory
    wake=SDL_CreateSemaphore(0);int started=0;
    for(int i=0;wake&&i<READERS;i++)if(SDL_Thread* t=SDL_CreateThread(reader,"enhanced art",nullptr)){SDL_DetachThread(t);++started;}
    if(!started){sheets.clear();return false;}
    present=true;return true;
}
/** A picture of the game arrives: is there an enhanced one for these pixels? */
void uploaded(GLuint id,int w,int h,GLenum format,GLenum type,int alignment,const void* from){
    if(!present)return;
    by_texture.erase(id);
    if(!from||type!=GL_UNSIGNED_BYTE||(format!=GL_RGBA&&format!=GL_RGB))return;
    bool size=false;for(const Sheet& s:sheets)if(s.w==w&&s.h==h){size=true;break;}
    if(!size)return;
    const size_t n=format==GL_RGBA?4:3,row=(static_cast<size_t>(w)*n+static_cast<size_t>(alignment)-1)/static_cast<size_t>(alignment)*static_cast<size_t>(alignment);
    uint64_t k=0,i=1;
    for(int y=0;y<h;y++){const unsigned char* p=static_cast<const unsigned char*>(from)+row*static_cast<size_t>(y);
        for(int x=0;x<w;x++,p+=n,i++){
            const uint32_t v=static_cast<uint32_t>(p[0])|static_cast<uint32_t>(p[1])<<8|static_cast<uint32_t>(p[2])<<16|(n==4?static_cast<uint32_t>(p[3]):255u)<<24;
            uint64_t m=i*0x9E3779B97F4A7C15ull;m^=m>>29;m|=1;k+=(static_cast<uint64_t>(v)+1)*m;}}
    auto s=by_key.find(k);if(s!=by_key.end())by_texture[id]=s->second;
}
void ask(int page,bool now){
    auto& a=asked[static_cast<size_t>(page)];if(a||failed)return;
    a=1;{std::lock_guard<std::mutex> g(lock);if(now)todo.push_front(page);else todo.push_back(page);}SDL_SemPost(wake);
}
/** One more block of pages. False: there is no memory for it, so the present ones have to do. */
bool grow(){
    while(JEK_GL(PFNGLGETERRORPROC,"glGetError")()!=GL_NO_ERROR){}
    GLuint t=0;JEK_GL(PFNGLGENTEXTURESPROC,"glGenTextures")(1,&t);
    JEK_GL(PFNGLACTIVETEXTUREPROC,"glActiveTexture")(GL_TEXTURE0+static_cast<GLenum>(batch::UNITS+arrays));batch::real.active=batch::UNITS+arrays;
    JEK_GL(PFNGLBINDTEXTUREPROC,"glBindTexture")(GL_TEXTURE_2D_ARRAY,t);
    JEK_GL(PFNGLTEXSTORAGE3DPROC,"glTexStorage3D")(GL_TEXTURE_2D_ARRAY,2,GL_RGBA8,side,side,layers);
    if(JEK_GL(PFNGLGETERRORPROC,"glGetError")()!=GL_NO_ERROR){JEK_GL(PFNGLDELETETEXTURESPROC,"glDeleteTextures")(1,&t);limit=arrays;if(!arrays)failed=true;return false;}
    auto set=JEK_GL(PFNGLTEXPARAMETERIPROC,"glTexParameteri");
    set(GL_TEXTURE_2D_ARRAY,GL_TEXTURE_MIN_FILTER,GL_LINEAR_MIPMAP_LINEAR);set(GL_TEXTURE_2D_ARRAY,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
    set(GL_TEXTURE_2D_ARRAY,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);set(GL_TEXTURE_2D_ARRAY,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
    array[arrays++]=t;slots.resize(slots.size()+static_cast<size_t>(layers));return true;
}
/** An unused place, or the one not drawn for the longest time. */
int room(){
    int best=-1;
    for(size_t i=0;i<slots.size();i++){if(slots[i].page<0)return static_cast<int>(i);if(slots[i].used+300<frame&&(best<0||slots[i].used<slots[static_cast<size_t>(best)].used))best=static_cast<int>(i);}
    const int next=static_cast<int>(slots.size());
    if(arrays<limit&&grow())return next;
    if(best>=0){where[static_cast<size_t>(slots[static_cast<size_t>(best)].page)]=-1;slots[static_cast<size_t>(best)].page=-1;++dropped;}
    return best;
}
Loaded now{-1,{}};int place_at=-1,strip=0;std::vector<int> later; // the page being uploaded; pages that found no place
/** Once a frame: uploads arrived pages in strips, for about four milliseconds so the frame stays short. */
void turn(){
    if(!present)return;
    ++frame;
    if(frame%120==0){for(int p:later)asked[static_cast<size_t>(p)]=0;later.clear();}
    if(enabled&&!failed&&arrays<EARLY&&arrays<limit&&frame>2){grow();return;} // early, while the loading picture is shown
    const long long until=batch::clock_ns()+4000000;constexpr int STRIPS=4;
    do{
        if(now.page<0){
            {std::lock_guard<std::mutex> g(lock);if(done.empty())return;now=std::move(done.front());done.pop_front();}
            strip=0;place_at=now.bytes.empty()?-1:room();
            if(place_at>=0)slots[static_cast<size_t>(place_at)]={now.page,frame};
            else if(!now.bytes.empty())later.push_back(now.page); // an unreadable page stays asked, so it is not tried again
        }
        if(place_at>=0){
            const int a=place_at/layers;
            if(batch::real.active!=batch::UNITS+a){JEK_GL(PFNGLACTIVETEXTUREPROC,"glActiveTexture")(GL_TEXTURE0+static_cast<GLenum>(batch::UNITS+a));batch::real.active=batch::UNITS+a;}
            const int level=strip<STRIPS?0:1,w=side>>level,h=level?w:w/STRIPS,y=level?0:strip*h;
            const unsigned char* from=now.bytes.data()+(level?level_bytes(skip)*4:static_cast<size_t>(w)*4*static_cast<size_t>(y));
            JEK_GL(PFNGLTEXSUBIMAGE3DPROC,"glTexSubImage3D")(GL_TEXTURE_2D_ARRAY,level,0,y,place_at%layers,w,h,1,GL_RGBA,GL_UNSIGNED_BYTE,from);
            if(++strip<=STRIPS)continue;
            slots[static_cast<size_t>(place_at)].used=frame;where[static_cast<size_t>(now.page)]=place_at;asked[static_cast<size_t>(now.page)]=0;++loaded;
        }
        now.page=-1;std::lock_guard<std::mutex> g(lock);--working;spare.push_back(std::move(now.bytes));
    }while(batch::clock_ns()<until);
}
struct Part{const Rect* r;float x0,y0,x1,y1;int slot;};
std::vector<Part> parts;
/** Draws one sprite from the enhanced pages. v: four corners of x,y,colour,u,v. False: use the original. */
bool quad(const Sheet& s,const GLfloat* v,const GLfloat* matrix){
    float u0=1e9f,v0=1e9f,u1=-1e9f,v1=-1e9f;for(int i=0;i<4;i++){const float u=v[5*i+3]*s.w,t=v[5*i+4]*s.h;u0=std::min(u0,u);u1=std::max(u1,u);v0=std::min(v0,t);v1=std::max(v1,t);}
    // some sprites reach a few columns past their picture (32 read from 29); there is nothing there to draw
    if(!(u0>-4.01f&&v0>-4.01f&&u1<s.w+4.01f&&v1<s.h+4.01f&&u1-u0>0.5f&&v1-v0>0.5f))return false;
    // position as a function of the place in the picture
    const float au=(v[8]-v[3])*s.w,av=(v[9]-v[4])*s.h,bu=(v[18]-v[3])*s.w,bv=(v[19]-v[4])*s.h,det=au*bv-av*bu;
    if(std::fabs(det)<0.2f)return false;
    const float ax=v[5]-v[0],ay=v[6]-v[1],bx=v[15]-v[0],by=v[16]-v[1];
    const float xu=(ax*bv-bx*av)/det,xv=(bx*au-ax*bu)/det,yu=(ay*bv-by*av)/det,yv=(by*au-ay*bu)/det,ou=v[3]*s.w,ov=v[4]*s.h;
    if(std::fabs(v[0]+(v[13]*s.w-ou)*xu+(v[14]*s.h-ov)*xv-v[10])>0.05f||std::fabs(v[1]+(v[13]*s.w-ou)*yu+(v[14]*s.h-ov)*yv-v[11])>0.05f)return false;
    parts.clear();bool all=true;
    for(uint32_t i=s.first;i<s.first+s.count;i++){const Rect& r=rects[i];
        const float x0=std::max(u0,static_cast<float>(r.x0)),y0=std::max(v0,static_cast<float>(r.y0)),x1=std::min(u1,static_cast<float>(r.x1)),y1=std::min(v1,static_cast<float>(r.y1));
        if(x1-x0<0.02f||y1-y0<0.02f)continue;
        const int slot=where[r.page];if(slot<0){ask(r.page,true);all=false;}else slots[static_cast<size_t>(slot)].used=frame;
        parts.push_back({&r,x0,y0,x1,y1,slot});}
    if(!all){for(uint32_t i=s.first;i<s.first+s.count;i++)if(where[rects[i].page]<0)ask(rects[i].page,false);return false;}
    GLuint color;std::memcpy(&color,v+2,4);const float px=1.0f/PIXELS;
    for(const Part& p:parts){
        batch::place_array(matrix,4);const GLuint q=static_cast<GLuint>(batch::vertices.size());
        const float unit=static_cast<float>(batch::UNITS+p.slot);
        // where the sprite ends inside a piece, stay half a pixel away from what lies beside it
        const float l=p.x0>p.r->x0?0.5f:0.f,t=p.y0>p.r->y0?0.5f:0.f,e=p.x1<p.r->x1?0.5f:0.f,b=p.y1<p.r->y1?0.5f:0.f;
        const float tx0=(p.r->x+(p.x0-p.r->x0)*4+l)*px,ty0=(p.r->y+(p.y0-p.r->y0)*4+t)*px,tx1=(p.r->x+(p.x1-p.r->x0)*4-e)*px,ty1=(p.r->y+(p.y1-p.r->y0)*4-b)*px;
        auto add=[&](float x,float y,float tx,float ty){const float du=x-ou,dv=y-ov;batch::vertices.push_back({v[0]+du*xu+dv*xv,v[1]+du*yu+dv*yv,color,tx,ty,unit});};
        add(p.x0,p.y0,tx0,ty0);add(p.x0,p.y1,tx0,ty1);add(p.x1,p.y1,tx1,ty1);add(p.x1,p.y0,tx1,ty0);
        for(GLuint k:{0u,1u,2u,2u,3u,0u})batch::indices.push_back(q+k);
    }
    return true;
}
const Sheet* find(GLuint texture){
    if(!present||!enabled||failed)return nullptr;
    auto t=by_texture.find(texture);return t==by_texture.end()?nullptr:&sheets[static_cast<size_t>(t->second)];
}
}
namespace batch {
void sprites(const GLfloat* from,const jint* texture,const jint* end,int runs,const GLfloat* matrix){
    int at=0;
    for(int r=0;r<runs;r++){
        const hd::Sheet* sheet=hd::find(static_cast<GLuint>(texture[r]));
        for(;at<end[r];at+=20){
            if(sheet&&hd::quad(*sheet,from+at,matrix))continue;
            int until=at+20;if(!sheet)until=end[r];              // without enhanced art the whole run goes at once
            const int n=(until-at)/5;
            const GLfloat unit=static_cast<GLfloat>(place(matrix,static_cast<GLuint>(texture[r]),static_cast<size_t>(n)));
            const GLuint base=static_cast<GLuint>(vertices.size());vertices.resize(base+static_cast<size_t>(n));
            for(int i=0;i<n;i++){Vertex& v=vertices[base+static_cast<GLuint>(i)];std::memcpy(&v,from+at+5*i,20);v.unit=unit;}
            for(GLuint q=base;q<base+static_cast<GLuint>(n);q+=4)for(GLuint k:{0u,1u,2u,2u,3u,0u})indices.push_back(q+k);
            if(!sheet){at=until;break;}
        }
        ++draws_in;
    }
}
}
