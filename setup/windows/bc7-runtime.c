#include <stddef.h>
int _fltused=1;
void*memset(void*d,int c,size_t n){void*r=d;__asm__ volatile("rep stosb":"+D"(d),"+c"(n):"a"(c):"memory");return r;}
void*memcpy(void*d,const void*s,size_t n){void*r=d;__asm__ volatile("rep movsb":"+D"(d),"+S"(s),"+c"(n)::"memory");return r;}
int _DllMainCRTStartup(void*a,unsigned b,void*c){return 1;}
