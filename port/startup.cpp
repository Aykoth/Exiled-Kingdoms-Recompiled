/* SPDX-License-Identifier: GPL-3.0-or-later */
#include "jni_checks.hpp"
#include "native_shader_control.hpp"
#include "vm_worker_control.hpp"
#include "resource_control.hpp"
#include "window_control.hpp"
#include "frame_control.hpp"
#include "shader_link_control.hpp"
#include "compiler_release_control.hpp"
#include "texture_draw_control.hpp"
#include "java_texture_bridge.hpp"
#include "timing_control.hpp"
#include <cerrno>
#include <atomic>
#include <cstdarg>
#include <cstdio>
#include <cstring>
#include <fcntl.h>
#include <unistd.h>
#include <sys/stat.h>
#include <minizip/unzip.h>
#include "start_screen.hpp"
using Initializer=void(*)();
extern "C" Initializer __jvm_init_array_start[],__jvm_init_array_end[];
extern "C" void jek058_heap_stats(char*,size_t);
extern "C" int sceSystemServiceLoadExec(const char* path,const char** arguments);
namespace {
JavaVM*vm=nullptr;
JNIEnv*env=nullptr;
FILE*logfile=nullptr;
FILE*persistent_log=nullptr;
static constexpr const char* journal_path="/data/JEK004-01.000.086-checkpoints.log";
unsigned checkpoint_sequence=0;
long long startup_log_us=0;
std::atomic<long long> vm_print_us{0};
std::atomic<unsigned> vm_print_count{0};
void add_time(long long& total,long long start){long long d=jek_timing::delta(start,jek_timing::now_us());if(d>=0)total+=d;}

static char journal_buffer[32768];
static size_t journal_used=0;
static unsigned journal_dropped=0;
bool keep(const char* message){
 return message&&(std::strstr(message,"NATIVE IMAGE")||std::strstr(message,"SPLASH")||std::strstr(message,"FAIL")||std::strstr(message,"TIMING")||std::strstr(message,"JAVA CHECKPOINT")||std::strstr(message,"JNI HANDOFF")||std::strstr(message,"CHECK ")||std::strstr(message,"VM WORKER")||std::strstr(message,"PERSISTENCE"));
}
void journal(const char*message){
 if(!persistent_log||!keep(message))return;
 unsigned seq=++checkpoint_sequence;
 size_t room=sizeof(journal_buffer)-journal_used;
 int n=std::snprintf(journal_buffer+journal_used,room,"JEK004 build=01.000.086 seq=%06u t_us=%lld %s\n",seq,jek_timing::elapsed(),message);
 if(n<0||static_cast<size_t>(n)>=room){++journal_dropped;return;}
 journal_used+=static_cast<size_t>(n);
}
void report(const char*message){
 if(!keep(message))return;
 if(logfile){const long long start=jek_timing::now_us();std::fprintf(logfile,"%s\n",message);std::fflush(logfile);add_time(startup_log_us,start);}
 journal(message);
}
void finish_journal(){
 if(!persistent_log)return;
 const long long start=jek_timing::now_us();
 const size_t written=std::fwrite(journal_buffer,1,journal_used,persistent_log);
 int flushed=std::fflush(persistent_log);
 int synced=fsync(fileno(persistent_log));
 if(logfile){std::fprintf(logfile,"SPLASH JOURNAL FINAL bytes=%zu/%zu dropped=%u flush=%d sync=%d elapsed_us=%lld\n",written,journal_used,journal_dropped,flushed,synced,jek_timing::delta(start,jek_timing::now_us()));std::fflush(logfile);}
 std::fclose(persistent_log);persistent_log=nullptr;
}
void flush_progress(){
 if(!persistent_log||journal_used==0)return;
 size_t n=std::fwrite(journal_buffer,1,journal_used,persistent_log);
 if(n==journal_used){journal_used=0;std::fflush(persistent_log);}
}
// Ordinary malloc/realloc ABI checks, performed briefly at existing boot stages.
// Volatile function pointers prevent compiler removal or malloc/realloc folding.
void heap_note(const char* phase){
    char stats[200];jek058_heap_stats(stats,sizeof(stats));
    char msg[288];std::snprintf(msg,sizeof(msg),"NATIVE IMAGE APP HEAP phase=%s %s",phase,stats);
    report(msg);
}
void allocator_sample(const char* phase) {
    void* (*volatile allocate)(size_t)=&std::malloc;
    void* (*volatile resize)(void*,size_t)=&std::realloc;
    void (*volatile release)(void*)=&std::free;
    auto note=[&](const char* op,size_t size,bool ok,int error_number){
        char msg[224];std::snprintf(msg,sizeof(msg),"NATIVE IMAGE ALLOC SAMPLE phase=%s api=%s bytes=%zu result=%s errno=%d",phase,op,size,ok?"PASS":"FAIL",error_number);
        report(msg);
    };
    const size_t sizes[]={4096,18568};
    for(size_t size : sizes) {
        errno=0;void* ptr=allocate(size);int error_number=errno;
        note("malloc",size,ptr!=nullptr,ptr?0:error_number);
        if(ptr)release(ptr);
    }
    errno=0;void* ptr=resize(nullptr,4096);int error_number=errno;
    note("realloc-null",4096,ptr!=nullptr,ptr?0:error_number);
    if(ptr)release(ptr);
    heap_note(phase);
    flush_progress();
}
void mark_nmt_report(){} // 051 does not parse or copy the shutdown NMT report into the journal.
void start_persistent_journal(){
 persistent_log=std::fopen(journal_path,"ab");
 if(!persistent_log){if(logfile){std::fprintf(logfile,"PERSISTENCE: FAIL cannot open %s errno=%d\n",journal_path,errno);std::fflush(logfile);}return;}
 report("SPLASH START bounded durable boot trace; periodic checkpoint flush");
}
bool initialized=false,attempted=false;
int status[4]{-1,-1,-1,-1};
void timing_summary(){
 char msg[240];std::snprintf(msg,sizeof(msg),"TIMING SUMMARY before_final_journal_us=%lld startup_log_us=%lld vm_print_us=%lld retained_records=%u dropped=%u journal_bytes=%zu",jek_timing::elapsed(),startup_log_us,vm_print_us.load(std::memory_order_relaxed),checkpoint_sequence,journal_dropped,journal_used);report(msg);
}
void stage(const char*text){report(text);}
int print_vm(FILE*,const char*format,va_list args){if(!logfile)return 0;const long long start=jek_timing::now_us();int n=std::vfprintf(logfile,format,args);std::fflush(logfile);const long long elapsed=jek_timing::delta(start,jek_timing::now_us());if(elapsed>=0)vm_print_us.fetch_add(elapsed,std::memory_order_relaxed);vm_print_count.fetch_add(1,std::memory_order_relaxed);return n;}
void exit_vm(int n){if(logfile){std::fprintf(logfile,"VM exit status %d\n",n);std::fflush(logfile);}}
void abort_vm(){stage("VM abort hook");}
void trace_probe(const char*text){stage(text?text:"JNI trace (null)");}
void JNICALL native_checkpoint(JNIEnv*e,jclass,jint number,jstring message){
 // This callback runs immediately before/after each Java I/O or JNI operation.
 char buffer[6144];
 const char*utf=message?e->GetStringUTFChars(message,nullptr):nullptr;
 std::snprintf(buffer,sizeof(buffer),"JAVA CHECKPOINT %d: %s",static_cast<int>(number),utf?utf:"<null>");
  report(buffer);
 if(number==33||number==29||number>=98||(number==30&&utf&&std::strstr(utf,"startup frame")))heap_note("java-checkpoint");
 flush_progress();
 if(utf)e->ReleaseStringUTFChars(message,utf);
}
int register_diagnostic_native(JNIEnv*e,jclass cls){
 JNINativeMethod m{const_cast<char*>("nativeCheckpoint"),const_cast<char*>("(ILjava/lang/String;)V"),reinterpret_cast<void*>(&native_checkpoint)};
 return e->RegisterNatives(cls,&m,1)==JNI_OK?0:-1718;
}

void compare_freedink_minizip(){
 const char*path="/app0/assets/java17/extra/jek003-small.zip";
 stage("MINIZIP START native regular file open");
 int fd=open(path,O_RDONLY);
 if(fd<0){char msg[128];std::snprintf(msg,sizeof(msg),"MINIZIP FAIL native open errno=%d",errno);stage(msg);return;}
 struct stat st{};
 int rc=fstat(fd,&st);
 char msg[192];std::snprintf(msg,sizeof(msg),"MINIZIP native fstat rc=%d size=%lld regular=%d errno=%d",rc,(long long)st.st_size,rc==0&&S_ISREG(st.st_mode),errno);
 stage(msg);close(fd);
 stage("MINIZIP START FreeDink unzOpen64 tiny ZIP");
 unzFile z=unzOpen64(path);
 stage(z?"MINIZIP PASS FreeDink unzOpen64 tiny ZIP":"MINIZIP FAIL FreeDink unzOpen64 tiny ZIP");
 if(!z)return;
 stage("MINIZIP START unzGoToFirstFile");
 rc=unzGoToFirstFile(z);
 std::snprintf(msg,sizeof(msg),"MINIZIP unzGoToFirstFile rc=%d",rc);stage(msg);
 if(rc==UNZ_OK){
  unz_file_info64 info{};char name[256]{};
  stage("MINIZIP START unzGetCurrentFileInfo64");
  rc=unzGetCurrentFileInfo64(z,&info,name,sizeof(name),nullptr,0,nullptr,0);
  std::snprintf(msg,sizeof(msg),"MINIZIP unzGetCurrentFileInfo64 rc=%d name=%s bytes=%llu",rc,name,(unsigned long long)info.uncompressed_size);stage(msg);
 }
 stage("MINIZIP START unzClose");
 rc=unzClose(z);
 std::snprintf(msg,sizeof(msg),"MINIZIP unzClose rc=%d",rc);stage(msg);
}
void finish(int i,int rc,const char*text){status[i]=rc? -1:1;char buffer[384];std::snprintf(buffer,sizeof(buffer),"CHECK %d result %d: %s",i,rc,text);report(buffer);}
void run(int i){
 if(i==0){
  if(initialized){finish(i,-1710,"Already initialized; relaunch to repeat");return;}
  logfile=std::fopen("/data/JEK004-01.000.086-vm.log","a");
  if(!logfile){finish(i,errno?errno:-1711,"Cannot create private probe log");return;}
  start_persistent_journal();
  if(!persistent_log){finish(i,-1721,"Persistent journal preflight FAILED; abort before VM");return;}
  stage("JEK-004 01.000.086 BYOA original game boot diagnostic");
  for(auto*p=__jvm_init_array_start;p!=__jvm_init_array_end;++p)if(*p)(*p)();
  initialized=true;finish(i,0,"Core constructors completed");return;
 }
 if(!initialized){finish(i,-1712,"Run core initialization first");return;}
 if(i==1){
  if(attempted){finish(i,-1713,"VM creation already attempted; relaunch");return;}
  attempted=true;
  FILE*f=std::fopen("/app0/assets/java17/lib/modules","rb");unsigned char magic[4]{};
  size_t n=f?std::fread(magic,1,4,f):0;if(f)std::fclose(f);
  if(n!=4||magic[0]!=0xda||magic[1]!=0xda||magic[2]!=0xfe||magic[3]!=0xca){finish(i,-1714,"Packaged Java17 image preflight failed");return;}
  JavaVMOption options[]={
      {const_cast<char*>("-Xint"),nullptr},{const_cast<char*>("-Xms16m"),nullptr},{const_cast<char*>("-Xmx128m"),nullptr},
   {const_cast<char*>("-XX:UseAVX=0"),nullptr},{const_cast<char*>("-XX:UseSSE=2"),nullptr},
   {const_cast<char*>("-XX:+UseSerialGC"),nullptr},{const_cast<char*>("-XX:ActiveProcessorCount=2"),nullptr},
   {const_cast<char*>("-XX:CompressedClassSpaceSize=32m"),nullptr},{const_cast<char*>("-XX:-UsePerfData"),nullptr},
   {const_cast<char*>("-Xshare:off"),nullptr},{const_cast<char*>("-Duser.timezone=UTC"),nullptr},
   // OpenJDK UnixFileSystem: always resolve relative paths against user.dir.
   // The PS5 java_props_md.c baseline sets user.dir=/app0. This existing JDK
   // setting avoids the initial getcwd comparison without altering File/NIO APIs.
   {const_cast<char*>("-Dsun.nio.fs.chdirAllowed=true"),nullptr},
   {const_cast<char*>("-Djava.io.tmpdir=/download0"),nullptr},{const_cast<char*>("-Duser.home=/download0"),nullptr},
   {const_cast<char*>("-Djava.class.path=/app0/assets/java17/classes:/data/ek-java/exiledkingdoms.exe:/app0/assets/java17/extra/jek-game-boot-086.jar"),nullptr},
   {const_cast<char*>("--add-opens=java.base/jdk.internal.loader=ALL-UNNAMED"),nullptr},
   {const_cast<char*>("--add-exports=java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED"),nullptr},
   {const_cast<char*>("-XX:ErrorFile=/data/JEK004-01.000.086-hs-error-%p.log"),nullptr},
   {const_cast<char*>("vfprintf"),reinterpret_cast<void*>(&print_vm)},
   {const_cast<char*>("exit"),reinterpret_cast<void*>(&exit_vm)},{const_cast<char*>("abort"),reinterpret_cast<void*>(&abort_vm)}
  };
  JavaVMInitArgs args{};args.version=JNI_VERSION_1_8;args.options=options;args.nOptions=sizeof(options)/sizeof(options[0]);args.ignoreUnrecognized=JNI_FALSE;
  stage("VM PROFILE Xms16m Xmx128m; NMT off");
  stage("Entering genuine Java17 JNI_CreateJavaVM");
  const long long vm_begin=jek_timing::now_us();
  int rc=JNI_CreateJavaVM(&vm,reinterpret_cast<void**>(&env),&args);
  jek_timing::phase(&report,"JNI_CreateJavaVM",vm_begin);
  if(rc==JNI_OK&&(!vm||!env))rc=-1715;
  if(rc!=JNI_OK){vm=nullptr;env=nullptr;}
  finish(i,rc,"VM creation returned");return;
 }
 if(!vm||!env){finish(i,-1716,"Create the VM first");return;}
 if(i==2){
  static unsigned char bytes[65536];FILE*f=std::fopen("/app0/assets/java17/classes/HelloLts.class","rb");
  size_t n=f?std::fread(bytes,1,sizeof(bytes),f):0;bool bad=!f||std::ferror(f)||!std::feof(f);if(f)std::fclose(f);
  if(bad){finish(i,-1717,"Probe class read failed");return;}
  stage("JEK-003 minizip comparison precedes Java code");compare_freedink_minizip();
  stage("Running original Java17 bytecode checks");int rc=ps5_lts_probe::run(env,bytes,n,&trace_probe,&register_diagnostic_native);
  if(env->ExceptionCheck()){env->ExceptionDescribe();env->ExceptionClear();}
  finish(i,rc,"Java17 and standalone GL SpriteBatch probe");return;
 }
 stage("Entering DestroyJavaVM");mark_nmt_report();const long long destroy_begin=jek_timing::now_us();int rc=vm->DestroyJavaVM();jek_timing::phase(&report,"DestroyJavaVM",destroy_begin);if(rc==JNI_OK){vm=nullptr;env=nullptr;}
 finish(i,rc,"DestroyJavaVM returned; relaunch for another VM");
}
}
extern "C" void jek055_image_alloc_note(const char* op,size_t size,int ok,int error_number){
 char message[180];
 std::snprintf(message,sizeof(message),"NATIVE IMAGE %s bytes=%zu result=%s errno=%d",op,size,ok?"PASS":"FAIL",error_number);
 report(message);flush_progress();
}
extern "C" void jek053_adopt_context(SDL_Window*,SDL_GLContext);
static int session(){
 jek_timing::begin();run(0);
 if(status[0]!=1){finish_journal();if(logfile)std::fclose(logfile);return 1;}
 static constexpr const char* game="/data/ek-java/exiledkingdoms.exe";
 mkdir("/data/ek-java",0777);   // so that there is a place to copy the game to
 const long long look_begin=jek_timing::now_us();
 const jek_start_screen::State copy=jek_start_screen::look(game);
 {char msg[96];std::snprintf(msg,sizeof(msg),"SPLASH GAME FILE %s",jek_start_screen::name(copy));report(msg);}
 jek_timing::phase(&report,"look_at_game_file",look_begin);
 allocator_sample("main-before-graphics");
 bool wr=false,sr=false;
 const long long gl_begin=jek_timing::now_us();
 bool window=jek_window_control::open(&report,wr);
 bool funcs=window&&jek_frame_control::prepare(&report);
 bool shader=funcs&&jek_shader_link_control::open(&report,sr);
 bool texture=shader&&jek_texture_draw_control::prepare(&report);
 if(texture&&copy!=jek_start_screen::READY)texture=jek_start_screen::wait(&report,&flush_progress,game,"/app0/assets/java17/extra/start-screens.zip",copy);
 bool warm=texture&&jek_texture_draw_control::present(&report,1920,1080,true);
 bool released=warm&&jek_compiler_release_control::run(&report);
 bool ready=released&&jek_shader_link_control::check(&report,"AFTER_COMPILER_RELEASE");
 jek_timing::phase(&report,"graphics_pre_vm",gl_begin);
 int rc=4;
 if(ready){
  report("SPLASH graphics ready; starting original game VM");flush_progress();allocator_sample("main-after-graphics");
  auto start=[]()->int{allocator_sample("worker-before-vm");run(1);if(status[1]==1)allocator_sample("worker-after-vm");return status[1]==1?0:1;};
  auto stop=[]()->int{if(vm&&env)run(3);return status[3]==1?0:1;};
  auto display=[]()->int{
   allocator_sample("main-before-attach");report("GAME BOOT SPLASH main graphics thread JNI attach ENTER");flush_progress();
   pthread_attr_t attr{};
   int stack_rc=pthread_attr_init(&attr);
   size_t stack_size=0;
   if(stack_rc==0){
     stack_rc=pthread_attr_get_np(pthread_self(),&attr);
     if(stack_rc==0)stack_rc=pthread_attr_getstacksize(&attr,&stack_size);
     pthread_attr_destroy(&attr);
   }
   char stack_msg[160];std::snprintf(stack_msg,sizeof(stack_msg),"GAME BOOT SPLASH main graphics stack rc=%d bytes=%zu",stack_rc,stack_size);
   report(stack_msg);flush_progress();
   JNIEnv* mainenv=nullptr;
   JavaVMAttachArgs args{JNI_VERSION_1_8,const_cast<char*>("JEK065-graphics-main"),nullptr};
   int attach=vm->AttachCurrentThread(reinterpret_cast<void**>(&mainenv),&args);
   if(attach!=JNI_OK||!mainenv){report("GAME BOOT FAIL attach main graphics thread");return 1;}
   report("GAME BOOT SPLASH main graphics thread JNI attach PASS");flush_progress();allocator_sample("main-after-attach");
   jek053_adopt_context(jek_window_control::window,jek_window_control::context);
   static unsigned char bytes[65536];FILE*f=std::fopen("/app0/assets/java17/classes/HelloLts.class","rb");
   size_t n=f?std::fread(bytes,1,sizeof(bytes),f):0;
   bool bad=!f||std::ferror(f)||!std::feof(f);if(f)std::fclose(f);
   int r=bad?-1717:ps5_lts_probe::run(mainenv,bytes,n,&trace_probe,&register_diagnostic_native);
   if(mainenv->ExceptionCheck()){mainenv->ExceptionDescribe();mainenv->ExceptionClear();r=-1708;}
   finish(2,r,"Actual original game boot on graphics thread");
   int detach=vm->DetachCurrentThread();
   if(detach!=JNI_OK){report("GAME BOOT FAIL main JNI detach");r=-1;}
   return r?1:0;
  };
  rc=jek_vm_worker::run(start,stop,display,&report);
 }
 if(rc==2){finish_journal();return rc;}
 bool tex_clean=jek_texture_draw_control::close(&report);bool shader_clean=jek_shader_link_control::close(&report);jek_window_control::close(&report);
 if((!tex_clean||!shader_clean)&&rc==0)rc=3;
 heap_note("after-cleanup");
 report(rc==0?"JEK-004 ORIGINAL GAME BOOT PASS":"JEK-004 ORIGINAL GAME BOOT FAIL");
 timing_summary();finish_journal();if(logfile)std::fclose(logfile);return rc;
}
// Returning from main reaches exit(), which the system reports as a crash. Ask the
// system to close the application instead, then wait for it to do so.
int main(){
 (void)session();
 (void)sceSystemServiceLoadExec("exit",nullptr);
 for(;;)sleep(1);
}
