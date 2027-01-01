// 061: the game's sound. Effects are decoded once when loaded; music is decoded while it plays. SDL calls mix() from its
// own thread, which never touches Java and never allocates.
#pragma GCC diagnostic push
#pragma GCC diagnostic ignored "-Wunused-function"
#pragma GCC diagnostic ignored "-Wsign-compare"
#pragma GCC diagnostic ignored "-Wextra"
#define MINIMP3_IMPLEMENTATION
#define MINIMP3_ONLY_MP3
#include "minimp3.h"
#pragma GCC diagnostic pop
#include <algorithm>
#include <memory>
namespace sound {
constexpr int RATE=48000,VOICES=32;
struct Source{bool stream;std::vector<uint8_t> file;size_t begin;std::vector<int16_t> pcm;int rate;};
struct Voice{
    Source* source=nullptr;int owner=0;uint32_t turn=0;bool paused=false,loop=false,ending=false;
    float volume=1,pitch=1,pan=0,left=0,right=0;
    size_t at=0;                       // next frame of pcm, or next byte of file
    double part=0;float past[4][2]={}; // the four frames the output is interpolated from
    int silence=0;
    mp3dec_t decoder;int16_t frame[MINIMP3_MAX_SAMPLES_PER_FRAME];int have=0,used=0,channels=2;
};
std::unordered_map<int,std::unique_ptr<Source>> sources;
Voice voices[VOICES];
int next_source=0;uint32_t next_turn=0;
SDL_AudioDeviceID device=0;bool tried=false;std::string status="not opened";
float peak=0;

struct Lock{Lock(){if(device)SDL_LockAudioDevice(device);}~Lock(){if(device)SDL_UnlockAudioDevice(device);}};

bool decode(Voice& v){
    const Source& s=*v.source;
    for(int guard=0;guard<64&&v.at<s.file.size();guard++){
        mp3dec_frame_info_t info;
        const int left=static_cast<int>(std::min<size_t>(s.file.size()-v.at,1<<20));
        const int n=mp3dec_decode_frame(&v.decoder,s.file.data()+v.at,left,v.frame,&info);
        if(info.frame_bytes<=0){v.at=s.file.size();break;}
        v.at+=static_cast<size_t>(info.frame_bytes);
        if(n>0){v.have=n;v.used=0;v.channels=info.channels;return true;}
    }
    return false;
}
void rewind(Voice& v){v.at=v.source->stream?v.source->begin:0;v.have=v.used=0;if(v.source->stream)mp3dec_init(&v.decoder);}
bool pull(Voice& v,float* out){
    const Source& s=*v.source;
    for(int pass=0;pass<2;pass++){
        if(s.stream){
            if(v.used<v.have||decode(v)){
                const int16_t* p=v.frame+v.used*v.channels;out[0]=p[0];out[1]=v.channels==2?p[1]:p[0];++v.used;return true;
            }
        }else if(v.at*2<s.pcm.size()){out[0]=s.pcm[v.at*2];out[1]=s.pcm[v.at*2+1];++v.at;return true;}
        if(!v.loop)return false;
        rewind(v);
    }
    return false;
}
void SDLCALL mix(void*,Uint8* raw,int bytes){
    auto* out=reinterpret_cast<int16_t*>(raw);const int frames=bytes/4;
    static float sum[8192];
    for(int done=0;done<frames;){
        const int n=std::min(frames-done,4096);std::memset(sum,0,sizeof(float)*2*static_cast<size_t>(n));
        for(Voice& v:voices){
            if(!v.source)continue;
            // Volume moves over about 5 ms, so starting, stopping and changing it do not click.
            const bool quiet=v.paused||v.ending;
            const float l=quiet?0:v.volume*std::min(1.0f,1-v.pan),r=quiet?0:v.volume*std::min(1.0f,1+v.pan),pace=1.0f/240;
            const double step=static_cast<double>(v.source->rate)*v.pitch/RATE;
            for(int i=0;i<n;i++){
                if(quiet&&v.left==0&&v.right==0){if(v.ending)v.source=nullptr;break;}
                v.left+=std::max(-pace,std::min(pace,l-v.left));v.right+=std::max(-pace,std::min(pace,r-v.right));
                for(v.part+=step;v.part>=1;v.part-=1){
                    std::memmove(v.past[0],v.past[1],sizeof(float)*6);
                    if(!pull(v,v.past[3])){v.past[3][0]=v.past[3][1]=0;++v.silence;}
                }
                if(v.silence>4){v.source=nullptr;break;}
                const float t=static_cast<float>(v.part);
                for(int c=0;c<2;c++){
                    const float a=v.past[0][c],b=v.past[1][c],d=v.past[2][c],e=v.past[3][c];
                    const float value=b+0.5f*t*(d-a+t*(2*a-5*b+4*d-e+t*(3*(b-d)+e-a)));
                    sum[2*i+c]+=value*(c?v.right:v.left);
                }
            }
        }
        for(int i=0;i<2*n;i++){
            const float x=sum[i];peak=std::max(peak,x<0?-x:x);
            out[2*done+i]=static_cast<int16_t>(x>32767?32767:x<-32768?-32768:x);
        }
        done+=n;
    }
}
void open(){
    if(tried)return;
    tried=true;
    SDL_AudioSpec want{};want.freq=RATE;want.format=AUDIO_S16SYS;want.channels=2;want.samples=1024;want.callback=mix;
    if(SDL_InitSubSystem(SDL_INIT_AUDIO)==0)device=SDL_OpenAudioDevice(nullptr,0,&want,nullptr,0);
    if(!device){status=std::string("silent: ")+SDL_GetError();return;}
    status=std::string("driver ")+(SDL_GetCurrentAudioDriver()?SDL_GetCurrentAudioDriver():"?")+" 48000 Hz";
    SDL_PauseAudioDevice(device,0);
}
Voice* find(jlong handle){
    const uint32_t turn=static_cast<uint32_t>(handle);if(!turn)return nullptr;
    for(Voice& v:voices)if(v.source&&v.turn==turn&&!v.ending)return &v;
    return nullptr;
}
}
extern "C" JNIEXPORT jstring JNICALL Java_JekAudio_nOpen(JNIEnv* e,jclass){sound::open();return e->NewStringUTF(sound::status.c_str());}
extern "C" JNIEXPORT jint JNICALL Java_JekAudio_nLoad(JNIEnv* e,jclass,jbyteArray data,jboolean stream){
    try{
        auto s=std::make_unique<sound::Source>();const jsize n=e->GetArrayLength(data);
        s->file.resize(static_cast<size_t>(n));e->GetByteArrayRegion(data,0,n,reinterpret_cast<jbyte*>(s->file.data()));
        const auto& f=s->file;s->stream=stream;s->begin=0;s->rate=0;
        if(n>10&&f[0]=='I'&&f[1]=='D'&&f[2]=='3')s->begin=std::min<size_t>(f.size(),10+(static_cast<size_t>(f[6]&127)<<21|static_cast<size_t>(f[7]&127)<<14|static_cast<size_t>(f[8]&127)<<7|static_cast<size_t>(f[9]&127)));
        auto decoder=std::make_unique<mp3dec_t>();mp3dec_init(decoder.get());std::vector<int16_t> frame(MINIMP3_MAX_SAMPLES_PER_FRAME);
        for(size_t at=s->begin;at<f.size();){
            mp3dec_frame_info_t info;const int got=mp3dec_decode_frame(decoder.get(),f.data()+at,static_cast<int>(f.size()-at),frame.data(),&info);
            if(info.frame_bytes<=0)break;
            at+=static_cast<size_t>(info.frame_bytes);if(got<=0)continue;
            s->rate=info.hz;if(stream)break;
            for(int i=0;i<got;i++){s->pcm.push_back(frame[static_cast<size_t>(i*info.channels)]);s->pcm.push_back(frame[static_cast<size_t>(i*info.channels+info.channels-1)]);}
        }
        if(!s->rate)return 0;
        if(!stream)std::vector<uint8_t>().swap(s->file);
        sound::Lock lock;const int id=++sound::next_source;sound::sources[id]=std::move(s);return id;
    }catch(const std::exception& x){raise(e,x);return 0;}
}
extern "C" JNIEXPORT void JNICALL Java_JekAudio_nFree(JNIEnv*,jclass,jint id){
    sound::Lock lock;auto s=sound::sources.find(id);if(s==sound::sources.end())return;
    for(auto& v:sound::voices){if(v.source==s->second.get())v.source=nullptr;}
    sound::sources.erase(s);
}
// Returns 0 when nothing is started; an effect takes the place of the oldest effect when all places are in use.
extern "C" JNIEXPORT jlong JNICALL Java_JekAudio_nPlay(JNIEnv*,jclass,jint id,jfloat volume,jfloat pitch,jfloat pan,jboolean loop){
    sound::Lock lock;auto s=sound::sources.find(id);if(!sound::device||s==sound::sources.end())return 0;
    sound::Voice* to=nullptr;
    for(auto& v:sound::voices){if(!v.source){to=&v;break;}if(!v.source->stream&&(!to||v.turn<to->turn))to=&v;}
    if(!to)return 0;
    to->source=s->second.get();to->owner=id;to->turn=++sound::next_turn;to->paused=to->ending=false;to->loop=loop;
    to->volume=volume;to->pitch=pitch;to->pan=pan;to->part=0;to->silence=0;std::memset(to->past,0,sizeof(to->past));
    to->left=to->source->stream?0:volume*std::min(1.0f,1-pan);to->right=to->source->stream?0:volume*std::min(1.0f,1+pan);
    sound::rewind(*to);return to->turn;
}
// what: 0 stop, 1 pause, 2 resume, 3 volume, 4 pitch, 5 pan, 6 loop. Handle 0 means every playing copy of the sound.
extern "C" JNIEXPORT void JNICALL Java_JekAudio_nSet(JNIEnv*,jclass,jint id,jlong handle,jint what,jfloat value){
    sound::Lock lock;sound::Voice* only=sound::find(handle);
    for(auto& v:sound::voices){
        if(!v.source||v.ending||(handle?&v!=only:v.owner!=id))continue;
        if(what==0)v.ending=true;else if(what==1)v.paused=true;else if(what==2)v.paused=false;else if(what==3)v.volume=value;
        else if(what==4)v.pitch=std::max(0.05f,std::min(4.0f,value));else if(what==5)v.pan=std::max(-1.0f,std::min(1.0f,value));else if(what==6)v.loop=value!=0;
    }
}
extern "C" JNIEXPORT jboolean JNICALL Java_JekAudio_nActive(JNIEnv*,jclass,jlong handle){sound::Lock lock;return sound::find(handle)!=nullptr;}
extern "C" JNIEXPORT jfloat JNICALL Java_JekAudio_nPeak(JNIEnv*,jclass){sound::Lock lock;const float p=sound::peak/32768;sound::peak=0;return p;}
extern "C" JNIEXPORT void JNICALL Java_JekAudio_nClose(JNIEnv*,jclass){if(sound::device){SDL_CloseAudioDevice(sound::device);sound::device=0;}}
