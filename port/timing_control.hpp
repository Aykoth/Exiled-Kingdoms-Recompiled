// Monotonic per-process wall-clock measurement. No platform state changes.
#pragma once
#include <time.h>
#include <cstdio>
namespace jek_timing {
inline long long now_us(){
 timespec ts{};
 if(clock_gettime(CLOCK_MONOTONIC,&ts)!=0)return -1;
 return static_cast<long long>(ts.tv_sec)*1000000LL+ts.tv_nsec/1000;
}
inline long long delta(long long begin,long long end){return begin>=0&&end>=begin?end-begin:-1;}
inline long long origin=-1;
inline void begin(){origin=now_us();}
inline long long elapsed(){return delta(origin,now_us());}
inline void phase(void(*note)(const char*),const char* name,long long start){
 char msg[160];std::snprintf(msg,sizeof(msg),"TIMING PHASE %s elapsed_us=%lld",name,delta(start,now_us()));note(msg);
}
}
