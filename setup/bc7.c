// BC7 mode 6 for a picture whose sides are multiples of 4. gcc -O3 -march=native -shared -fPIC -o bc7.so bc7.c -lm
#include <stdint.h>
#include <string.h>
#include <math.h>
static const int W[16]={0,4,9,13,17,21,26,30,34,38,43,47,51,55,60,64};
static void put(uint8_t*o,int*at,unsigned v,int n){for(int i=0;i<n;i++,++*at)if(v>>i&1)o[*at>>3]|=(uint8_t)(1u<<(*at&7));}
static float fit(float p[16][4],const float a[4],const float b[4],int e[2][4],int pb[2],int ix[16]){
    const float*s[2]={a,b};
    for(int k=0;k<2;k++){float best=1e30f;for(int q=0;q<2;q++){int t[4];float d=0;for(int c=0;c<4;c++){int v=(int)lrintf((s[k][c]-q)/2);v=v<0?0:v>127?127:v;t[c]=v;float z=s[k][c]-(float)(v*2+q);d+=z*z;}
        if(d<best){best=d;pb[k]=q;memcpy(e[k],t,sizeof t);}}}
    float P[16][4];for(int i=0;i<16;i++)for(int c=0;c<4;c++){int x=e[0][c]*2+pb[0],y=e[1][c]*2+pb[1];P[i][c]=(float)(((64-W[i])*x+W[i]*y+32)>>6);}
    float err=0;for(int n=0;n<16;n++){float best=1e30f;for(int i=0;i<16;i++){float d=0;for(int c=0;c<4;c++){float z=p[n][c]-P[i][c];d+=z*z;}if(d<best){best=d;ix[n]=i;}}err+=best;}
    return err;
}
static void block(float p[16][4],uint8_t*out){
    float m[4]={0},C[4][4]={{0}};for(int n=0;n<16;n++)for(int c=0;c<4;c++)m[c]+=p[n][c]/16;
    for(int n=0;n<16;n++)for(int a=0;a<4;a++)for(int b=0;b<4;b++)C[a][b]+=(p[n][a]-m[a])*(p[n][b]-m[b]);
    float v[4]={1,1,1,1};for(int k=0;k<6;k++){float t[4]={0},l=0;for(int a=0;a<4;a++){for(int b=0;b<4;b++)t[a]+=C[a][b]*v[b];l=fmaxf(l,fabsf(t[a]));}if(l<1e-6f)break;for(int a=0;a<4;a++)v[a]=t[a]/l;}
    float l=0;for(int c=0;c<4;c++)l+=v[c]*v[c];l=1/sqrtf(l);float lo=1e9f,hi=-1e9f;
    for(int n=0;n<16;n++){float d=0;for(int c=0;c<4;c++)d+=(p[n][c]-m[c])*v[c]*l;lo=fminf(lo,d);hi=fmaxf(hi,d);}
    float a[4],b[4];for(int c=0;c<4;c++){a[c]=fminf(255,fmaxf(0,m[c]+v[c]*l*lo));b[c]=fminf(255,fmaxf(0,m[c]+v[c]*l*hi));}
    int e[2][4],pb[2],ix[16];float best=fit(p,a,b,e,pb,ix);
    for(int r=0;r<2&&best>0;r++){ // least squares for the chosen steps
        float aa=0,ab=0,bb=0,x[4]={0},y[4]={0};for(int n=0;n<16;n++){float t=(float)W[ix[n]]/64,s=1-t;aa+=s*s;ab+=s*t;bb+=t*t;for(int c=0;c<4;c++){x[c]+=s*p[n][c];y[c]+=t*p[n][c];}}
        float det=aa*bb-ab*ab;if(fabsf(det)<1e-4f)break;
        for(int c=0;c<4;c++){a[c]=fminf(255,fmaxf(0,(x[c]*bb-y[c]*ab)/det));b[c]=fminf(255,fmaxf(0,(y[c]*aa-x[c]*ab)/det));}
        int e2[2][4],p2[2],i2[16];float z=fit(p,a,b,e2,p2,i2);if(z>=best)break;best=z;memcpy(e,e2,sizeof e);memcpy(pb,p2,sizeof pb);memcpy(ix,i2,sizeof ix);}
    if(ix[0]&8){for(int c=0;c<4;c++){int t=e[0][c];e[0][c]=e[1][c];e[1][c]=t;}int t=pb[0];pb[0]=pb[1];pb[1]=t;for(int n=0;n<16;n++)ix[n]=15-ix[n];}
    memset(out,0,16);int at=0;put(out,&at,64,7);for(int c=0;c<4;c++)for(int k=0;k<2;k++)put(out,&at,(unsigned)e[k][c],7);put(out,&at,(unsigned)pb[0],1);put(out,&at,(unsigned)pb[1],1);
    for(int n=0;n<16;n++)put(out,&at,(unsigned)ix[n],n?4:3);
}
void encode(const uint8_t*s,int w,int h,uint8_t*out){
    for(int y=0;y<h;y+=4)for(int x=0;x<w;x+=4,out+=16){
        float p[16][4];int any=0;for(int j=0;j<4;j++)for(int i=0;i<4;i++)for(int c=0;c<4;c++){uint8_t v=s[((y+j)*w+x+i)*4+c];p[j*4+i][c]=v;if(c==3)any|=v;}
        if(!any){memset(out,0,16);out[0]=64;continue;}
        block(p,out);
    }
}
