// 061: merges the game's sprite draws. libGDX sends one small draw for every change of texture, several hundred a frame
// on a tile map. State calls are remembered here and sent only when something really needs them, so consecutive sprite
// draws that differ only in texture become one draw with up to sixteen textures. The drawing order never changes.
namespace batch {
constexpr GLuint UNKNOWN=~0u;
constexpr int UNITS=12;                       // units 12 to 15 belong to hd.inc
struct Vertex{GLfloat x,y;GLuint color;GLfloat u,v;GLfloat unit;};
struct Program{GLint matrix,sampler;GLfloat m[16];bool dirty;};
struct Buffer{std::vector<unsigned char> bytes;GLenum usage;bool dirty;};
struct State{GLuint program,vao,array,tex[UNITS];int active;int blend;GLenum func[4];int depth;};
struct Key{GLfloat m[16];int blend;GLenum func[4];};
State want{},real{};
bool started=false;
std::unordered_map<GLuint,GLuint> want_index,real_index,source; // per vertex array: index buffers, latest vertex buffer
std::unordered_map<GLuint,int> layout;
std::unordered_map<GLuint,Buffer> held;
std::unordered_map<GLuint,Program> programs;
std::unordered_map<GLuint,int> shaders;                          // 1 sprite vertex shader, 2 sprite fragment shader
std::unordered_map<GLuint,int> attached;
std::vector<Vertex> vertices;std::vector<GLuint> indices;
GLuint textures[UNITS];int used=0;Key key{};
GLuint own_program=0,own_vao=0,own_vertices=0,own_indices=0;GLint own_matrix=-1;
int view[4]={-1,-1,-1,-1},clip[4]={-1,-1,-1,-1};
jint draws_in=0,draws_out=0;long long busy=0;
bool enabled=true;
GLuint client=0;const void* client_from=nullptr;size_t client_bytes=0; // light meshes, which have no buffer of their own

long long clock_ns(){return static_cast<long long>(SDL_GetPerformanceCounter()*(1e9/static_cast<double>(SDL_GetPerformanceFrequency())));}
void start(){
    if(started)return;
    started=true;want.func[0]=want.func[2]=GL_ONE;want.depth=1;
    real.program=real.vao=real.array=UNKNOWN;for(GLuint& t:real.tex)t=UNKNOWN;
    real.active=real.blend=real.depth=-1;
}
GLuint compile(GLenum kind,const std::string& text){
    GLuint s=JEK_GL(PFNGLCREATESHADERPROC,"glCreateShader")(kind);const char* p=text.c_str();
    JEK_GL(PFNGLSHADERSOURCEPROC,"glShaderSource")(s,1,&p,nullptr);JEK_GL(PFNGLCOMPILESHADERPROC,"glCompileShader")(s);
    GLint ok=0;JEK_GL(PFNGLGETSHADERIVPROC,"glGetShaderiv")(s,GL_COMPILE_STATUS,&ok);
    if(!ok){char log[600]="";JEK_GL(PFNGLGETSHADERINFOLOGPROC,"glGetShaderInfoLog")(s,sizeof(log),nullptr,log);throw std::runtime_error(std::string("Sprite batch shader: ")+log);}
    return s;
}
void build(){
    const std::string vs="#version 330 core\nlayout(location=0) in vec2 p;layout(location=1) in vec4 c;layout(location=2) in vec2 t;layout(location=3) in float k;\n"
        "uniform mat4 m;out vec4 color;out vec2 uv;flat out int unit;\n"
        "void main(){color=c;color.a=color.a*(255.0/254.0);uv=t;unit=int(k+0.5);gl_Position=m*vec4(p,0.0,1.0);}\n";
    // The 4K sampling is the one in JekArtShader.java.
    std::string fs="#version 330 core\nin vec4 color;in vec2 uv;flat in int unit;out vec4 result;uniform sampler2D s[12];uniform sampler2DArray big[4];uniform float layers;\n"
        "vec4 art(sampler2D t,vec2 dx,vec2 dy){\n";
    if(output_scale>1)fs+=
        " ivec2 size=textureSize(t,0);vec2 rate=(abs(dx)+abs(dy))*vec2(size);\n"
        " if(max(rate.x,rate.y)<=0.99){\n"
        "  vec2 p=uv*vec2(size)-0.5;ivec2 i=ivec2(floor(p)),last=size-1;vec2 f=p-floor(p);\n"
        "  vec4 a=texelFetch(t,clamp(i,ivec2(0),last),0),b=texelFetch(t,clamp(i+ivec2(1,0),ivec2(0),last),0);\n"
        "  vec4 c=texelFetch(t,clamp(i+ivec2(0,1),ivec2(0),last),0),d=texelFetch(t,clamp(i+ivec2(1,1),ivec2(0),last),0);\n"
        "  vec4 o=vec4(a.a,b.a,c.a,d.a),w=vec4((1.0-f.x)*(1.0-f.y),f.x*(1.0-f.y),(1.0-f.x)*f.y,f.x*f.y)*o;\n"
        "  float cover=w.x+w.y+w.z+w.w;if(cover<=0.0)return vec4(0.0);\n"
        "  vec3 rgb=(a.rgb*w.x+b.rgb*w.y+c.rgb*w.z+d.rgb*w.w)/cover;\n"
        "  float hard=f.y<0.5?(f.x<0.5?o.x:o.y):(f.x<0.5?o.z:o.w);\n"
        "  float most=max(max(o.x,o.y),max(o.z,o.w)),least=min(min(o.x,o.y),min(o.z,o.w));\n"
        "  cover=least<0.002&&most>0.998&&(hard<0.002||hard>0.998)&&all(lessThan(o*(1.0-o),vec4(0.002)))?hard:max(cover,hard);\n"
        "  return vec4(rgb,cover);}\n";
    fs+=" return textureGrad(t,uv,dx,dy);}\nvoid main(){vec2 dx=dFdx(uv),dy=dFdy(uv);vec4 c;\n"
        "if(unit>=12){int n=unit-12,l=int(layers);vec3 at=vec3(uv,float(n%l));switch(n/l){case 0:c=textureGrad(big[0],at,dx,dy);break;case 1:c=textureGrad(big[1],at,dx,dy);break;"
        "case 2:c=textureGrad(big[2],at,dx,dy);break;default:c=textureGrad(big[3],at,dx,dy);}result=color*c;return;}\nswitch(unit){\n";
    for(int i=1;i<UNITS;i++){const std::string n=std::to_string(i);fs+="case "+n+":c=art(s["+n+"],dx,dy);break;\n";}
    fs+="default:c=art(s[0],dx,dy);}result=color*c;}\n";
    GLuint a=compile(GL_VERTEX_SHADER,vs),b=compile(GL_FRAGMENT_SHADER,fs);
    own_program=JEK_GL(PFNGLCREATEPROGRAMPROC,"glCreateProgram")();
    JEK_GL(PFNGLATTACHSHADERPROC,"glAttachShader")(own_program,a);JEK_GL(PFNGLATTACHSHADERPROC,"glAttachShader")(own_program,b);
    JEK_GL(PFNGLLINKPROGRAMPROC,"glLinkProgram")(own_program);
    GLint ok=0;JEK_GL(PFNGLGETPROGRAMIVPROC,"glGetProgramiv")(own_program,GL_LINK_STATUS,&ok);if(!ok)throw std::runtime_error("Sprite batch program did not link");
    JEK_GL(PFNGLDELETESHADERPROC,"glDeleteShader")(a);JEK_GL(PFNGLDELETESHADERPROC,"glDeleteShader")(b);
    own_matrix=JEK_GL(PFNGLGETUNIFORMLOCATIONPROC,"glGetUniformLocation")(own_program,"m");
    JEK_GL(PFNGLUSEPROGRAMPROC,"glUseProgram")(own_program);real.program=own_program;
    GLint units[UNITS];for(int i=0;i<UNITS;i++)units[i]=i;
    JEK_GL(PFNGLUNIFORM1IVPROC,"glUniform1iv")(JEK_GL(PFNGLGETUNIFORMLOCATIONPROC,"glGetUniformLocation")(own_program,"s"),UNITS,units);
    const GLint big[4]={UNITS,UNITS+1,UNITS+2,UNITS+3};
    JEK_GL(PFNGLUNIFORM1IVPROC,"glUniform1iv")(JEK_GL(PFNGLGETUNIFORMLOCATIONPROC,"glGetUniformLocation")(own_program,"big"),4,big);
    JEK_GL(PFNGLUNIFORM1FPROC,"glUniform1f")(JEK_GL(PFNGLGETUNIFORMLOCATIONPROC,"glGetUniformLocation")(own_program,"layers"),32.0f);
    JEK_GL(PFNGLGENVERTEXARRAYSPROC,"glGenVertexArrays")(1,&own_vao);
    JEK_GL(PFNGLGENBUFFERSPROC,"glGenBuffers")(1,&own_vertices);JEK_GL(PFNGLGENBUFFERSPROC,"glGenBuffers")(1,&own_indices);
    JEK_GL(PFNGLBINDVERTEXARRAYPROC,"glBindVertexArray")(own_vao);real.vao=own_vao;
    JEK_GL(PFNGLBINDBUFFERPROC,"glBindBuffer")(GL_ELEMENT_ARRAY_BUFFER,own_indices);
    JEK_GL(PFNGLBINDBUFFERPROC,"glBindBuffer")(GL_ARRAY_BUFFER,own_vertices);real.array=own_vertices;
    auto point=[](GLuint i,GLint n,GLenum t,GLboolean norm,size_t at){
        JEK_GL(PFNGLVERTEXATTRIBPOINTERPROC,"glVertexAttribPointer")(i,n,t,norm,sizeof(Vertex),reinterpret_cast<const void*>(at));
        JEK_GL(PFNGLENABLEVERTEXATTRIBARRAYPROC,"glEnableVertexAttribArray")(i);};
    point(0,2,GL_FLOAT,GL_FALSE,offsetof(Vertex,x));point(1,4,GL_UNSIGNED_BYTE,GL_TRUE,offsetof(Vertex,color));
    point(2,2,GL_FLOAT,GL_FALSE,offsetof(Vertex,u));point(3,1,GL_FLOAT,GL_FALSE,offsetof(Vertex,unit));
}
void set_texture(int unit,GLuint id){
    if(real.tex[unit]==id)return;
    if(real.active!=unit){JEK_GL(PFNGLACTIVETEXTUREPROC,"glActiveTexture")(GL_TEXTURE0+static_cast<GLenum>(unit));real.active=unit;}
    JEK_GL(PFNGLBINDTEXTUREPROC,"glBindTexture")(GL_TEXTURE_2D,id);real.tex[unit]=id;
}
void set_blend(int on,const GLenum* f){
    if(real.blend!=on){if(on)JEK_GL(PFNGLENABLEPROC,"glEnable")(GL_BLEND);else JEK_GL(PFNGLDISABLEPROC,"glDisable")(GL_BLEND);real.blend=on;}
    if(std::memcmp(real.func,f,sizeof(real.func))!=0){JEK_GL(PFNGLBLENDFUNCSEPARATEPROC,"glBlendFuncSeparate")(f[0],f[1],f[2],f[3]);std::memcpy(real.func,f,sizeof(real.func));}
}
void flush(){
    if(indices.empty())return;
    const long long t=clock_ns();
    if(!own_program)build();
    if(real.program!=own_program){JEK_GL(PFNGLUSEPROGRAMPROC,"glUseProgram")(own_program);real.program=own_program;}
    if(real.vao!=own_vao){JEK_GL(PFNGLBINDVERTEXARRAYPROC,"glBindVertexArray")(own_vao);real.vao=own_vao;}
    if(real.array!=own_vertices){JEK_GL(PFNGLBINDBUFFERPROC,"glBindBuffer")(GL_ARRAY_BUFFER,own_vertices);real.array=own_vertices;}
    JEK_GL(PFNGLUNIFORMMATRIX4FVPROC,"glUniformMatrix4fv")(own_matrix,1,GL_FALSE,key.m);
    set_blend(key.blend,key.blend?key.func:real.blend<0?want.func:real.func);
    for(int i=0;i<used;i++)set_texture(i,textures[i]);
    JEK_GL(PFNGLBUFFERDATAPROC,"glBufferData")(GL_ARRAY_BUFFER,static_cast<GLsizeiptr>(vertices.size()*sizeof(Vertex)),vertices.data(),GL_STREAM_DRAW);
    JEK_GL(PFNGLBUFFERDATAPROC,"glBufferData")(GL_ELEMENT_ARRAY_BUFFER,static_cast<GLsizeiptr>(indices.size()*sizeof(GLuint)),indices.data(),GL_STREAM_DRAW);
    JEK_GL(PFNGLDRAWELEMENTSPROC,"glDrawElements")(GL_TRIANGLES,static_cast<GLsizei>(indices.size()),GL_UNSIGNED_INT,nullptr);
    vertices.clear();indices.clear();used=0;++draws_out;busy+=clock_ns()-t;
}
/** Sends the merged sprites, then makes the real GL state what the game asked for. */
void sync(){
    start();flush();
    if(real.program!=want.program){JEK_GL(PFNGLUSEPROGRAMPROC,"glUseProgram")(want.program);real.program=want.program;}
    auto p=programs.find(want.program);
    if(p!=programs.end()&&p->second.dirty){JEK_GL(PFNGLUNIFORMMATRIX4FVPROC,"glUniformMatrix4fv")(p->second.matrix,1,GL_FALSE,p->second.m);p->second.dirty=false;}
    for(int i=0;i<UNITS;i++)set_texture(i,want.tex[i]);
    if(real.active!=want.active){JEK_GL(PFNGLACTIVETEXTUREPROC,"glActiveTexture")(GL_TEXTURE0+static_cast<GLenum>(want.active));real.active=want.active;}
    if(real.vao!=want.vao){JEK_GL(PFNGLBINDVERTEXARRAYPROC,"glBindVertexArray")(want.vao);real.vao=want.vao;}
    if(want.vao){
        const GLuint w=want_index[want.vao];auto r=real_index.find(want.vao);
        if(r==real_index.end()||r->second!=w){JEK_GL(PFNGLBINDBUFFERPROC,"glBindBuffer")(GL_ELEMENT_ARRAY_BUFFER,w);real_index[want.vao]=w;}
    }
    if(real.array!=want.array){JEK_GL(PFNGLBINDBUFFERPROC,"glBindBuffer")(GL_ARRAY_BUFFER,want.array);real.array=want.array;}
    set_blend(want.blend,want.func);
    if(real.depth!=want.depth){JEK_GL(PFNGLDEPTHMASKPROC,"glDepthMask")(want.depth?GL_TRUE:GL_FALSE);real.depth=want.depth;}
}
/** Uploads vertex data that was only kept here; needed before a draw that cannot be merged. */
void upload_held(){
    for(auto& h:held)if(h.second.dirty){
        JEK_GL(PFNGLBINDBUFFERPROC,"glBindBuffer")(GL_ARRAY_BUFFER,h.first);real.array=h.first;
        JEK_GL(PFNGLBUFFERDATAPROC,"glBufferData")(GL_ARRAY_BUFFER,static_cast<GLsizeiptr>(h.second.bytes.size()),h.second.bytes.data(),h.second.usage);h.second.dirty=false;
    }
    if(real.array!=want.array){JEK_GL(PFNGLBINDBUFFERPROC,"glBindBuffer")(GL_ARRAY_BUFFER,want.array);real.array=want.array;}
}
int classify(const char* text){
    const std::string s=text;
    auto has=[&](const char* x){return s.find(x)!=std::string::npos;};
    size_t uniforms=0;for(size_t at=s.find("uniform ");at!=std::string::npos;at=s.find("uniform ",at+1))++uniforms;
    if(uniforms!=1)return 0;
    if(has("uniform mat4 u_projTrans;")&&has("v_color = a_color;")&&has("v_color.a = v_color.a * (255.0/254.0);")&&has("v_texCoords = a_texCoord0;")&&has("u_projTrans * a_position;"))return 1;
    if(has("uniform sampler2D u_texture;")&&(has("gl_FragColor = v_color * jekArt(u_texture, v_texCoords);")||has("gl_FragColor = v_color * texture2D(u_texture, v_texCoords);")))return 2;
    return 0;
}
void linked(GLuint program){
    programs.erase(program);
    if(!enabled||attached[program]!=3)return;
    Program p{};auto at=JEK_GL(PFNGLGETUNIFORMLOCATIONPROC,"glGetUniformLocation");
    p.matrix=at(program,"u_projTrans");p.sampler=at(program,"u_texture");
    if(p.matrix>=0&&p.sampler>=0)programs[program]=p;
}
void pointer(GLint size,GLenum type,GLsizei stride,GLint off){
    int& l=layout[want.vao];
    if(stride!=20)l=8;
    else if(size==2&&type==GL_FLOAT&&off==0)l|=1;
    else if(size==4&&type==GL_UNSIGNED_BYTE&&off==8)l|=2;
    else if(size==2&&type==GL_FLOAT&&off==12)l|=4;
    else l=8;
}
/** Makes room for n vertices drawn with this matrix, texture and the wanted blending. Returns the texture's place. */
int place(const GLfloat* matrix,GLuint texture,size_t n){
    Key k{};std::memcpy(k.m,matrix,sizeof(k.m));k.blend=want.blend;if(k.blend)std::memcpy(k.func,want.func,sizeof(k.func));
    int unit=0;while(unit<used&&textures[unit]!=texture)++unit;
    if(!indices.empty()&&(unit==UNITS||vertices.size()+n>60000||std::memcmp(&k,&key,sizeof(k))!=0)){flush();unit=0;}
    if(indices.empty())key=k;
    if(unit==used)textures[used++]=texture;
    return unit;
}
/** The same for quads from the big textures of hd.inc, which need no place of their own. */
void place_array(const GLfloat* matrix,size_t n){
    Key k{};std::memcpy(k.m,matrix,sizeof(k.m));k.blend=want.blend;if(k.blend)std::memcpy(k.func,want.func,sizeof(k.func));
    if(!indices.empty()&&(vertices.size()+n>60000||std::memcmp(&k,&key,sizeof(k))!=0))flush();
    if(indices.empty())key=k;
}
void sprites(const GLfloat*,const jint*,const jint*,int,const GLfloat*);
bool draw(GLenum mode,GLsizei count,GLenum type,GLint off){
    if(mode!=GL_TRIANGLES||type!=GL_UNSIGNED_SHORT||count<=0||off<0)return false;
    auto p=programs.find(want.program);if(p==programs.end())return false;
    auto l=layout.find(want.vao);if(l==layout.end()||l->second!=7)return false;
    auto s=source.find(want.vao);if(s==source.end())return false;
    auto h=held.find(s->second);if(h==held.end()||h->second.bytes.size()%20!=0)return false;
    auto x=index_shadow.find(want_index[want.vao]);
    if(x==index_shadow.end()||x->second.size()<static_cast<size_t>(off)+static_cast<size_t>(count)*2)return false;
    const size_t n=h->second.bytes.size()/20;
    const unsigned char* ix=x->second.data()+off;
    for(GLsizei i=0;i<count;i++){uint16_t v;std::memcpy(&v,ix+2*i,2);if(v>=n)return false;}
    const int unit=place(p->second.m,want.tex[0],n);
    const GLuint base=static_cast<GLuint>(vertices.size());
    vertices.resize(base+n);const unsigned char* from=h->second.bytes.data();
    for(size_t i=0;i<n;i++){Vertex& v=vertices[base+i];std::memcpy(&v,from+20*i,20);v.unit=static_cast<GLfloat>(unit);}
    for(GLsizei i=0;i<count;i++){uint16_t v;std::memcpy(&v,ix+2*i,2);indices.push_back(base+v);}
    return true;
}
void forget_texture(GLuint id){
    for(GLuint& t:want.tex){if(t==id)t=0;}
    for(GLuint& t:real.tex){if(t==id)t=UNKNOWN;}
}
void forget_buffer(GLuint id){
    held.erase(id);
    if(want.array==id)want.array=0;
    if(real.array==id)real.array=UNKNOWN;
    for(auto& v:want_index){if(v.second==id)v.second=0;}
    for(auto& v:real_index){if(v.second==id)v.second=UNKNOWN;}
}
void forget_vao(GLuint id){
    want_index.erase(id);real_index.erase(id);source.erase(id);layout.erase(id);
    if(want.vao==id)want.vao=0;
    if(real.vao==id)real.vao=UNKNOWN;
}
}
GLuint bound_indices(){return batch::want_index[batch::want.vao];}
void ready(){assert_owner();batch::sync();}
void remembered(){assert_owner();batch::start();}
bool same_box(int* old,int x,int y,int w,int h){
    const int now[4]={x,y,w,h};if(std::memcmp(old,now,sizeof(now))==0)return true;
    std::memcpy(old,now,sizeof(now));return false;
}
