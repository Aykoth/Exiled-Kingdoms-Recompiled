// 059: remaining GL entry points used by libGDX, Box2D lighting and framebuffers.
extern "C" JNIEXPORT jint JNICALL Java_GdxGlDispatch_nInts(JNIEnv* e,jclass,jint op,jint a,jint b,jint c,jint d,jint f,jint g,jint h,jint i){
    try{ready();
    switch(op){
    case 0:JEK_GL(PFNGLBINDFRAMEBUFFERPROC,"glBindFramebuffer")(a,b);if(a!=GL_READ_FRAMEBUFFER)on_screen=b==0;return 0;
    case 1:JEK_GL(PFNGLBINDRENDERBUFFERPROC,"glBindRenderbuffer")(a,b);return 0;
    case 2:return static_cast<jint>(JEK_GL(PFNGLCHECKFRAMEBUFFERSTATUSPROC,"glCheckFramebufferStatus")(a));
    case 3:JEK_GL(PFNGLFRAMEBUFFERRENDERBUFFERPROC,"glFramebufferRenderbuffer")(a,b,c,d);return 0;
    case 4:JEK_GL(PFNGLFRAMEBUFFERTEXTURE2DPROC,"glFramebufferTexture2D")(a,b,c,d,f);return 0;
    case 5:JEK_GL(PFNGLRENDERBUFFERSTORAGEPROC,"glRenderbufferStorage")(a,b,c,d);return 0;
    case 6:JEK_GL(PFNGLGENERATEMIPMAPPROC,"glGenerateMipmap")(a);return 0;
    case 7:JEK_GL(PFNGLBLENDEQUATIONPROC,"glBlendEquation")(a);return 0;
    case 8:JEK_GL(PFNGLBLENDEQUATIONSEPARATEPROC,"glBlendEquationSeparate")(a,b);return 0;
    case 9:JEK_GL(PFNGLCULLFACEPROC,"glCullFace")(a);return 0;
    case 10:JEK_GL(PFNGLDEPTHFUNCPROC,"glDepthFunc")(a);return 0;
    case 11:JEK_GL(PFNGLFRONTFACEPROC,"glFrontFace")(a);return 0;
    case 12:JEK_GL(PFNGLSTENCILFUNCPROC,"glStencilFunc")(a,b,static_cast<GLuint>(c));return 0;
    case 13:JEK_GL(PFNGLSTENCILMASKPROC,"glStencilMask")(static_cast<GLuint>(a));return 0;
    case 14:JEK_GL(PFNGLSTENCILOPPROC,"glStencilOp")(a,b,c);return 0;
    case 15:JEK_GL(PFNGLCOLORMASKPROC,"glColorMask")(a!=0,b!=0,c!=0,d!=0);return 0;
    case 16:JEK_GL(PFNGLFLUSHPROC,"glFlush")();return 0;
    case 17:JEK_GL(PFNGLFINISHPROC,"glFinish")();return 0;
    case 18:JEK_GL(PFNGLUNIFORM2IPROC,"glUniform2i")(a,b,c);return 0;
    case 19:JEK_GL(PFNGLUNIFORM3IPROC,"glUniform3i")(a,b,c,d);return 0;
    case 20:JEK_GL(PFNGLUNIFORM4IPROC,"glUniform4i")(a,b,c,d,f);return 0;
    case 21:JEK_GL(PFNGLDETACHSHADERPROC,"glDetachShader")(a,b);return 0;
    case 22:return JEK_GL(PFNGLISENABLEDPROC,"glIsEnabled")(a);
    case 23:return JEK_GL(PFNGLISTEXTUREPROC,"glIsTexture")(a);
    case 24:JEK_GL(PFNGLVERTEXATTRIBDIVISORPROC,"glVertexAttribDivisor")(a,b);return 0;
    case 25:JEK_GL(PFNGLDRAWARRAYSINSTANCEDPROC,"glDrawArraysInstanced")(a,b,c,d);return 0;
    case 26:JEK_GL(PFNGLCOPYTEXIMAGE2DPROC,"glCopyTexImage2D")(a,b,c,d,f,g,h,i);return 0;
    case 27:JEK_GL(PFNGLCOPYTEXSUBIMAGE2DPROC,"glCopyTexSubImage2D")(a,b,c,d,f,g,h,i);return 0;
    case 28:JEK_GL(PFNGLCLEARSTENCILPROC,"glClearStencil")(a);return 0;
    case 29:JEK_GL(PFNGLVALIDATEPROGRAMPROC,"glValidateProgram")(a);return 0;
    case 30:{GLuint id=0;JEK_GL(PFNGLGENFRAMEBUFFERSPROC,"glGenFramebuffers")(1,&id);return id;}
    case 31:{GLuint id=0;JEK_GL(PFNGLGENRENDERBUFFERSPROC,"glGenRenderbuffers")(1,&id);return id;}
    case 32:{GLuint id=a;JEK_GL(PFNGLDELETEFRAMEBUFFERSPROC,"glDeleteFramebuffers")(1,&id);return 0;}
    case 33:{GLuint id=a;JEK_GL(PFNGLDELETERENDERBUFFERSPROC,"glDeleteRenderbuffers")(1,&id);return 0;}
    default:throw std::runtime_error("Unknown integer GL operation");
    }}catch(const std::exception& x){raise(e,x);return 0;}
}
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nFloats(JNIEnv* e,jclass,jint op,jint i,jfloat a,jfloat b,jfloat c,jfloat d){
    try{ready();
    switch(op){
    case 0:JEK_GL(PFNGLVERTEXATTRIB4FPROC,"glVertexAttrib4f")(i,a,b,c,d);return;
    case 1:JEK_GL(PFNGLCLEARDEPTHPROC,"glClearDepth")(a);return;
    case 2:JEK_GL(PFNGLBLENDCOLORPROC,"glBlendColor")(a,b,c,d);return;
    case 3:JEK_GL(PFNGLDEPTHRANGEPROC,"glDepthRange")(a,b);return;
    case 4:JEK_GL(PFNGLPOLYGONOFFSETPROC,"glPolygonOffset")(a,b);return;
    default:throw std::runtime_error("Unknown float GL operation");
    }}catch(const std::exception& x){raise(e,x);}
}
// kind: 1-4 float vectors, 11-14 int vectors, 22/23 float matrices.
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nUniformv(JNIEnv* e,jclass,jint kind,jint loc,jint count,jboolean tr,jobject p,jint off){
    try{ready();void* v=data(e,p,off);auto* fp=static_cast<const GLfloat*>(v);auto* ip=static_cast<const GLint*>(v);const GLboolean t=tr?GL_TRUE:GL_FALSE;
    switch(kind){
    case 1:JEK_GL(PFNGLUNIFORM1FVPROC,"glUniform1fv")(loc,count,fp);return;
    case 2:JEK_GL(PFNGLUNIFORM2FVPROC,"glUniform2fv")(loc,count,fp);return;
    case 3:JEK_GL(PFNGLUNIFORM3FVPROC,"glUniform3fv")(loc,count,fp);return;
    case 4:JEK_GL(PFNGLUNIFORM4FVPROC,"glUniform4fv")(loc,count,fp);return;
    case 11:JEK_GL(PFNGLUNIFORM1IVPROC,"glUniform1iv")(loc,count,ip);return;
    case 12:JEK_GL(PFNGLUNIFORM2IVPROC,"glUniform2iv")(loc,count,ip);return;
    case 13:JEK_GL(PFNGLUNIFORM3IVPROC,"glUniform3iv")(loc,count,ip);return;
    case 14:JEK_GL(PFNGLUNIFORM4IVPROC,"glUniform4iv")(loc,count,ip);return;
    case 22:JEK_GL(PFNGLUNIFORMMATRIX2FVPROC,"glUniformMatrix2fv")(loc,count,t,fp);return;
    case 23:JEK_GL(PFNGLUNIFORMMATRIX3FVPROC,"glUniformMatrix3fv")(loc,count,t,fp);return;
    default:throw std::runtime_error("Unknown uniform vector kind");
    }}catch(const std::exception& x){raise(e,x);}
}
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nTexSubImage(JNIEnv* e,jclass,jint t,jint l,jint x,jint y,jint w,jint h,jint f,jint ty,jobject p,jint off){
    try{ready();JEK_GL(PFNGLTEXSUBIMAGE2DPROC,"glTexSubImage2D")(t,l,x,y,w,h,f,ty,data(e,p,off));}catch(const std::exception& ex){raise(e,ex);}
}
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nIntegers(JNIEnv* e,jclass,jint name,jintArray out){
    try{ready();GLint v[16]={};JEK_GL(PFNGLGETINTEGERVPROC,"glGetIntegerv")(name,v);jint o[16];for(int i=0;i<16;i++)o[i]=v[i];e->SetIntArrayRegion(out,0,16,o);}catch(const std::exception& x){raise(e,x);}
}
extern "C" JNIEXPORT void JNICALL Java_GdxGlDispatch_nBindAttrib(JNIEnv* e,jclass,jint program,jint index,jstring name){
    try{ready();Utf u(e,name);JEK_GL(PFNGLBINDATTRIBLOCATIONPROC,"glBindAttribLocation")(program,index,u.p);}catch(const std::exception& x){raise(e,x);}
}

#ifdef JEK_DESKTOP
#define PAD_SYSTEM SDL_INIT_GAMECONTROLLER
#define PAD_CLOSE SDL_GameControllerClose
#define PAD_STICK(p) SDL_GameControllerGetJoystick(p)
#else
#define PAD_SYSTEM SDL_INIT_JOYSTICK
#define PAD_CLOSE SDL_JoystickClose
#define PAD_STICK(p) (p)
#endif
// Controller, text entry and quit events. SDL is pumped by the graphics thread only.
namespace {
#ifndef JEK_DESKTOP
SDL_Joystick* pad=nullptr;
std::string typed;
bool quit_requested=false,text_done=false;
void open_first_pad(){
    for(int i=0;!pad&&i<SDL_NumJoysticks();++i)pad=SDL_JoystickOpen(i);
}
#else
SDL_GameController* pad=nullptr;
std::string typed;
// Mouse and keyboard for the PC version: groups of four numbers, read by JekInput once per frame.
std::vector<jint> pc;bool pc_on=false;std::vector<SDL_Cursor*>* cursors=nullptr;
void note(int kind,int a,int b=0,int c=0){if(pc_on&&pc.size()<4*256)pc.insert(pc.end(),{kind,a,b,c});}
int gdx_key(const SDL_Keysym& k){
    const SDL_Keycode s=k.sym;
    if(s>='a'&&s<='z')return 29+(s-'a');
    if(s>='0'&&s<='9')return 7+(s-'0');
    // the row of numbers also where it types letters without Shift, as on a French keyboard
    if(k.scancode>=SDL_SCANCODE_1&&k.scancode<=SDL_SCANCODE_9&&(s<'a'||s>'z'))return 8+(k.scancode-SDL_SCANCODE_1);
    if(k.scancode==SDL_SCANCODE_0)return 7;
    if(s>=SDLK_F1&&s<=SDLK_F12)return 244+(s-SDLK_F1);
    if(s>=SDLK_KP_1&&s<=SDLK_KP_9)return 145+(s-SDLK_KP_1);
    switch(s){
        case SDLK_UP:return 19;case SDLK_DOWN:return 20;case SDLK_LEFT:return 21;case SDLK_RIGHT:return 22;case SDLK_KP_0:return 144;
        case SDLK_COMMA:return 55;case SDLK_PERIOD:return 56;case SDLK_LALT:return 57;case SDLK_RALT:return 58;case SDLK_LSHIFT:return 59;case SDLK_RSHIFT:return 60;
        case SDLK_TAB:return 61;case SDLK_SPACE:return 62;case SDLK_RETURN:case SDLK_KP_ENTER:return 66;case SDLK_BACKSPACE:return 67;case SDLK_BACKQUOTE:return 68;
        case SDLK_MINUS:case SDLK_KP_MINUS:return 69;case SDLK_EQUALS:return 70;case SDLK_LEFTBRACKET:return 71;case SDLK_RIGHTBRACKET:return 72;case SDLK_BACKSLASH:return 73;
        case SDLK_SEMICOLON:return 74;case SDLK_QUOTE:return 75;case SDLK_SLASH:case SDLK_KP_DIVIDE:return 76;case SDLK_KP_PLUS:return 81;case SDLK_KP_MULTIPLY:return 17;
        case SDLK_PAGEUP:return 92;case SDLK_PAGEDOWN:return 93;case SDLK_DELETE:return 112;case SDLK_LCTRL:return 129;case SDLK_RCTRL:return 130;case SDLK_ESCAPE:return 131;
        case SDLK_END:return 132;case SDLK_INSERT:return 133;case SDLK_HOME:return 3;default:return 0;
    }
}
void note_event(const SDL_Event& e){
    if(!pc_on)return;
    switch(e.type){
        case SDL_KEYDOWN:{
            const int k=gdx_key(e.key.keysym);if(k&&!e.key.repeat)note(1,k);
            const char typed_key=k==67?8:k==66?13:k==112?127:0;if(typed_key)note(3,typed_key);
            break;}
        case SDL_KEYUP:{const int k=gdx_key(e.key.keysym);if(k)note(2,k);break;}
        case SDL_TEXTINPUT:for(const unsigned char* p=reinterpret_cast<const unsigned char*>(e.text.text);*p;){ // UTF-8, basic plane
            int c=*p++,more=c>=0xF0?3:c>=0xE0?2:c>=0xC0?1:0;if(more)c&=0x3F>>more;
            while(more-->0&&*p)c=c<<6|(*p++&0x3F);
            if(c>=32&&c<0xFFFF)note(3,c);}
            break;
        case SDL_MOUSEBUTTONDOWN:case SDL_MOUSEBUTTONUP:{
            const int b=e.button.button==SDL_BUTTON_LEFT?0:e.button.button==SDL_BUTTON_RIGHT?1:e.button.button==SDL_BUTTON_MIDDLE?2:-1;
            if(b>=0)note(e.type==SDL_MOUSEBUTTONDOWN?4:5,e.button.x,e.button.y,b);
            break;}
        case SDL_MOUSEMOTION:if(pc.size()>=4&&pc[pc.size()-4]==6){pc[pc.size()-3]=e.motion.x;pc[pc.size()-2]=e.motion.y;}else note(6,e.motion.x,e.motion.y);break;
        case SDL_MOUSEWHEEL:note(7,e.wheel.y,e.wheel.x);break;
        case SDL_WINDOWEVENT:if(e.window.event==SDL_WINDOWEVENT_FOCUS_LOST)note(8,0);break;
        default:break;
    }
}
bool quit_requested=false,text_done=false;
void open_first_pad(){
    for(int i=0;!pad&&i<SDL_NumJoysticks();++i)if(SDL_IsGameController(i))pad=SDL_GameControllerOpen(i);
}
void read_pad(jint* v){
    constexpr struct{SDL_GameControllerButton from;int to;} names[]={{SDL_CONTROLLER_BUTTON_A,0},{SDL_CONTROLLER_BUTTON_B,1},{SDL_CONTROLLER_BUTTON_X,2},{SDL_CONTROLLER_BUTTON_Y,3},
     {SDL_CONTROLLER_BUTTON_BACK,4},{SDL_CONTROLLER_BUTTON_START,6},{SDL_CONTROLLER_BUTTON_LEFTSTICK,7},{SDL_CONTROLLER_BUTTON_RIGHTSTICK,8},{SDL_CONTROLLER_BUTTON_LEFTSHOULDER,9},
     {SDL_CONTROLLER_BUTTON_RIGHTSHOULDER,10},{SDL_CONTROLLER_BUTTON_DPAD_UP,11},{SDL_CONTROLLER_BUTTON_DPAD_DOWN,12},{SDL_CONTROLLER_BUTTON_DPAD_LEFT,13},{SDL_CONTROLLER_BUTTON_DPAD_RIGHT,14}};
    v[0]|=1;
    for(const auto& n:names)if(SDL_GameControllerGetButton(pad,n.from))v[1]|=1<<n.to;
    for(int i=0;i<6;i++)v[2+i]=SDL_GameControllerGetAxis(pad,static_cast<SDL_GameControllerAxis>(i));
    if(v[6]>12000)v[1]|=1<<15;
    if(v[7]>12000)v[1]|=1<<16;
}
#endif
}
extern "C" JNIEXPORT jstring JNICALL Java_JekPad_nOpen(JNIEnv* e,jclass){
    SDL_SetHint(SDL_HINT_JOYSTICK_ALLOW_BACKGROUND_EVENTS,"1");
    if(SDL_InitSubSystem(PAD_SYSTEM)!=0){std::string m=std::string("unavailable: ")+SDL_GetError();return e->NewStringUTF(m.c_str());}
    open_first_pad();
#ifdef JEK_DESKTOP
    char m[200];std::snprintf(m,sizeof(m),"joysticks=%d opened=%s",SDL_NumJoysticks(),pad?SDL_GameControllerName(pad):"none");
#else
    char m[160];std::snprintf(m,sizeof(m),"joysticks=%d opened=%d axes=%d buttons=%d",SDL_NumJoysticks(),pad!=nullptr,pad?SDL_JoystickNumAxes(pad):0,pad?SDL_JoystickNumButtons(pad):0);
#endif
    return e->NewStringUTF(m);
}
// out: [0] flags (1 connected, 2 quit, 4 keyboard shown, 8 text finished), [1] buttons, [2..7] axes
extern "C" JNIEXPORT void JNICALL Java_JekPad_nPoll(JNIEnv* e,jclass,jintArray out){
    SDL_Event ev;
    while(SDL_PollEvent(&ev)){
#ifdef JEK_DESKTOP
        note_event(ev);
#endif
        if(ev.type==SDL_QUIT)quit_requested=true;
        else if(ev.type==SDL_TEXTINPUT)typed+=ev.text.text;
        else if(ev.type==SDL_KEYDOWN&&ev.key.keysym.scancode==SDL_SCANCODE_RETURN)text_done=true;
        else if(ev.type==SDL_JOYDEVICEREMOVED&&pad&&ev.jdevice.which==SDL_JoystickInstanceID(PAD_STICK(pad))){PAD_CLOSE(pad);pad=nullptr;}
    }
    if(!pad)open_first_pad();
    jint v[8]={};
#ifdef JEK_DESKTOP
    if(pad&&SDL_GameControllerGetAttached(pad))read_pad(v);
#else
    if(pad&&SDL_JoystickGetAttached(pad)){
        v[0]|=1;
        int n=SDL_JoystickNumButtons(pad);if(n>31)n=31;
        for(int i=0;i<n;i++)if(SDL_JoystickGetButton(pad,i))v[1]|=1<<i;
        int axes=SDL_JoystickNumAxes(pad);if(axes>6)axes=6;
        for(int i=0;i<axes;i++)v[2+i]=SDL_JoystickGetAxis(pad,i);
    }
#endif
    if(quit_requested)v[0]|=2;
    if(window&&SDL_IsScreenKeyboardShown(window))v[0]|=4;
    if(text_done){v[0]|=8;text_done=false;}
    e->SetIntArrayRegion(out,0,8,v);
}
extern "C" JNIEXPORT void JNICALL Java_JekPad_nTextInput(JNIEnv*,jclass,jboolean on){
    if(on){typed.clear();text_done=false;SDL_StopTextInput();SDL_StartTextInput();}else SDL_StopTextInput();
}
extern "C" JNIEXPORT jstring JNICALL Java_JekPad_nTakeText(JNIEnv* e,jclass){
    // Only basic-plane text is forwarded; NewStringUTF accepts it unchanged.
    std::string s;s.swap(typed);
    for(unsigned char c:s)if(c>=0xF0)return e->NewStringUTF("");
    return e->NewStringUTF(s.c_str());
}
extern "C" JNIEXPORT void JNICALL Java_JekPad_nClose(JNIEnv*,jclass){
    if(pad){PAD_CLOSE(pad);pad=nullptr;}
    if(SDL_WasInit(PAD_SYSTEM))SDL_QuitSubSystem(PAD_SYSTEM);
}
#ifdef JEK_DESKTOP
/** The PC version only: from here on, mouse and keyboard are passed on. */
extern "C" JNIEXPORT void JNICALL Java_JekPad_nPc(JNIEnv*,jclass){pc_on=true;SDL_StartTextInput();}
extern "C" JNIEXPORT jint JNICALL Java_JekPad_nEvents(JNIEnv* e,jclass,jintArray out){
    const jint n=std::min<jint>(e->GetArrayLength(out),static_cast<jint>(pc.size()));
    if(n>0)e->SetIntArrayRegion(out,0,n,pc.data());
    pc.clear();return n/4;
}
/** One of the game's own mouse pointers, 32 bits a pixel. Returns its number. */
extern "C" JNIEXPORT jint JNICALL Java_JekPad_nCursor(JNIEnv* e,jclass,jobject pixels,jint w,jint h,jint x,jint y){
    static std::vector<SDL_Cursor*> all;
    void* p=e->GetDirectBufferAddress(pixels);if(!p||e->GetDirectBufferCapacity(pixels)<jlong(w)*h*4)return -1;
    SDL_Surface* s=SDL_CreateRGBSurfaceWithFormatFrom(p,w,h,32,w*4,SDL_PIXELFORMAT_RGBA32);if(!s)return -1;
    SDL_Cursor* c=SDL_CreateColorCursor(s,x,y);SDL_FreeSurface(s);if(!c)return -1;
    all.push_back(c);cursors=&all;return static_cast<jint>(all.size()-1);
}
extern "C" JNIEXPORT void JNICALL Java_JekPad_nPoint(JNIEnv*,jclass,jint id,jboolean show){
    if(cursors&&id>=0&&id<static_cast<jint>(cursors->size()))SDL_SetCursor((*cursors)[static_cast<size_t>(id)]);
    SDL_ShowCursor(show?SDL_ENABLE:SDL_DISABLE);
}
#endif
