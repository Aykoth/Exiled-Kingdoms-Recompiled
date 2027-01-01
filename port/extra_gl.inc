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
