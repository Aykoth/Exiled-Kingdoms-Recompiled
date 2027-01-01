// SPDX-License-Identifier: Apache-2.0
#pragma once
#include <pthread.h>
#if !defined(__linux__)
#include <pthread_np.h>
#endif
#include <cstdio>
#include <atomic>
#include <time.h>
namespace jek_vm_worker {
struct State {
    int (*start)(); int (*stop)(); void (*note)(const char*);
    std::atomic<int> ready{0}; std::atomic<bool> release{false};
    int stop_rc=99;
};
inline void pause(){const timespec delay{0,10000000};nanosleep(&delay,nullptr);}
inline void stack_note(void (*note)(const char*),const char* label,int rc,size_t bytes){
    char msg[160];std::snprintf(msg,sizeof(msg),"VM WORKER STACK %s rc=%d bytes=%zu",label,rc,bytes);note(msg);
}
inline void* entry(void* p){
    auto& state=*static_cast<State*>(p);
    pthread_attr_t actual{};size_t size=0;int rc_query=0;
#if defined(__linux__)
    rc_query=pthread_getattr_np(pthread_self(),&actual);
    if(!rc_query){rc_query=pthread_attr_getstacksize(&actual,&size);pthread_attr_destroy(&actual);}
#else
    rc_query=pthread_attr_init(&actual);
    if(!rc_query){
        rc_query=pthread_attr_get_np(pthread_self(),&actual);
        if(!rc_query)rc_query=pthread_attr_getstacksize(&actual,&size);
        pthread_attr_destroy(&actual);
    }
#endif
    stack_note(state.note,"running",rc_query,size);
    const int rc=state.start();
    state.ready.store(rc==0?1:-1,std::memory_order_release);
    if(rc!=0)return nullptr;
    while(!state.release.load(std::memory_order_acquire))pause();
    state.stop_rc=state.stop();return nullptr;
}
// One test per process. Main remains the graphics owner and never uses worker JNI env.
inline int run(int (*start)(),int (*stop)(),int (*render)(),void (*note)(const char*)){
    static State state{};state.start=start;state.stop=stop;state.note=note;state.ready.store(0);state.release.store(false);state.stop_rc=99;
    constexpr size_t requested=2u*1024u*1024u;
    pthread_attr_t attr{};int rc=pthread_attr_init(&attr);
    if(rc){stack_note(note,"attr_init failed",rc,0);return 1;}
    size_t default_size=0;int default_rc=pthread_attr_getstacksize(&attr,&default_size);
    stack_note(note,"default",default_rc,default_size);
    rc=pthread_attr_setstacksize(&attr,requested);
    stack_note(note,"requested",rc,requested);
    if(rc){pthread_attr_destroy(&attr);return 1;}
    size_t configured=0;rc=pthread_attr_getstacksize(&attr,&configured);
    stack_note(note,"configured",rc,configured);
    if(rc||configured<requested){pthread_attr_destroy(&attr);note("VM WORKER FAIL configured stack");return 1;}
    pthread_t thread{};note("VM WORKER ENTER create");
    rc=pthread_create(&thread,&attr,&entry,&state);
    int destroy_rc=pthread_attr_destroy(&attr);
    if(destroy_rc)stack_note(note,"attr_destroy failed",destroy_rc,0);
    if(rc){stack_note(note,"create failed",rc,configured);return 1;}
    int ready=0;while((ready=state.ready.load(std::memory_order_acquire))==0)pause();
    int render_rc=99;
    if(ready==1){note("VM WORKER PASS ready; main retained for graphics");render_rc=render();}
    else note("VM WORKER FAIL startup");
    note("VM WORKER ENTER release/join");state.release.store(true,std::memory_order_release);
    if(pthread_join(thread,nullptr)!=0){note("VM WORKER FAIL join");return 2;}
    note("VM WORKER PASS joined");return ready==1&&render_rc==0&&state.stop_rc==0?0:3;
}
}
