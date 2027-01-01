// SPDX-License-Identifier: Apache-2.0
#pragma once
#include <pthread.h>
#include <sys/resource.h>
#include <cerrno>
#include <cstdio>
#include <cstdlib>
namespace jek_resource_control {
inline bool sample(void (*note)(const char*),const char* phase) {
    char msg[192];
    auto record=[&](const char* tag,int rc,long value){
        std::snprintf(msg,sizeof(msg),"RESOURCE %s %s rc=%d value=%ld",phase,tag,rc,value);note(msg);
    };
    // Observe standard process accounting, not a memory limit or current RSS.
    rusage usage{};errno=0;
    int rc=getrusage(RUSAGE_SELF,&usage);int saved=errno;
    record("getrusage peak_rss",rc,rc==0?usage.ru_maxrss:saved);
    bool ok=rc==0;
    // One small, ordinary allocation, immediately released.
    constexpr size_t bytes=4096;errno=0;
    void* mem=std::malloc(bytes);saved=errno;const bool allocated=mem!=nullptr;
    if(allocated){auto* v=static_cast<volatile unsigned char*>(mem);v[0]=17;v[bytes-1]=23;std::free(mem);}
    record("malloc_4KiB",allocated?0:-1,allocated?1:0);ok=ok&&allocated;
    record("malloc_4KiB_errno",0,saved);
    // One native mutex and one native condition, never retained or repeated.
    pthread_mutex_t mutex{};rc=pthread_mutex_init(&mutex,nullptr);
    record("pthread_mutex_init",rc,0);ok=ok&&rc==0;
    if(!rc){int d=pthread_mutex_destroy(&mutex);record("pthread_mutex_destroy",d,0);ok=ok&&d==0;}
    pthread_cond_t cond{};rc=pthread_cond_init(&cond,nullptr);
    record("pthread_cond_init",rc,0);ok=ok&&rc==0;
    if(!rc){int d=pthread_cond_destroy(&cond);record("pthread_cond_destroy",d,0);ok=ok&&d==0;}
    return ok;
}
}
