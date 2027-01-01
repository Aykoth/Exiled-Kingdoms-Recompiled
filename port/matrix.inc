// The libGDX inside the GOG copy (1.9.8) has its matrix work in native code; later versions have it in Java. Column by column: m[row+4*column].
namespace jek_matrix {
struct Floats{JNIEnv* e;jfloatArray a;jfloat* p;bool keep;
 Floats(JNIEnv* e,jfloatArray a,bool keep):e(e),a(a),p(static_cast<jfloat*>(e->GetPrimitiveArrayCritical(a,nullptr))),keep(keep){}
 ~Floats(){if(p)e->ReleasePrimitiveArrayCritical(a,p,keep?0:JNI_ABORT);}};
inline float minor3(const float* m,int r,int c){
 int i[3],j[3];for(int k=0,a=0,b=0;k<4;k++){if(k!=r)i[a++]=k;if(k!=c)j[b++]=k;}
 auto v=[&](int x,int y){return m[i[x]+4*j[y]];};
 return v(0,0)*(v(1,1)*v(2,2)-v(1,2)*v(2,1))-v(0,1)*(v(1,0)*v(2,2)-v(1,2)*v(2,0))+v(0,2)*(v(1,0)*v(2,1)-v(1,1)*v(2,0));
}
inline float det(const float* m){float d=0;for(int c=0;c<4;c++)d+=(c&1?-1.f:1.f)*m[4*c]*minor3(m,0,c);return d;}
// part 0: 3x3 and place; 1: the same, then divided by w; 2: 3x3 only
inline void vec(const float* m,float* v,int part){
 const float x=v[0],y=v[1],z=v[2],t=part==2?0.f:1.f;float w=1;
 if(part==1)w=1.f/(x*m[3]+y*m[7]+z*m[11]+m[15]);
 for(int r=0;r<3;r++)v[r]=(x*m[r]+y*m[r+4]+z*m[r+8]+t*m[r+12])*w;
}
inline void apply(JNIEnv* e,jfloatArray m,jfloatArray v,int part){Floats a(e,m,false),b(e,v,true);if(a.p&&b.p)vec(a.p,b.p,part);}
}
#define JEK_MATRIX(type,name) extern "C" JNIEXPORT type JNICALL Java_com_badlogic_gdx_math_Matrix4_##name
JEK_MATRIX(void,mul)(JNIEnv* e,jclass,jfloatArray ma,jfloatArray mb){ // a=a*b; both may be the same array
 float a[16],b[16],r[16];e->GetFloatArrayRegion(ma,0,16,a);e->GetFloatArrayRegion(mb,0,16,b);if(e->ExceptionCheck())return;
 for(int c=0;c<4;c++)for(int i=0;i<4;i++)r[i+4*c]=a[i]*b[4*c]+a[i+4]*b[4*c+1]+a[i+8]*b[4*c+2]+a[i+12]*b[4*c+3];
 e->SetFloatArrayRegion(ma,0,16,r);
}
JEK_MATRIX(jfloat,det)(JNIEnv* e,jclass,jfloatArray m){float a[16];e->GetFloatArrayRegion(m,0,16,a);return e->ExceptionCheck()?0.f:jek_matrix::det(a);}
JEK_MATRIX(jboolean,inv)(JNIEnv* e,jclass,jfloatArray m){
 float a[16],r[16];e->GetFloatArrayRegion(m,0,16,a);if(e->ExceptionCheck())return JNI_FALSE;
 const float d=jek_matrix::det(a);if(d==0)return JNI_FALSE;
 for(int i=0;i<4;i++)for(int c=0;c<4;c++)r[i+4*c]=((i+c)&1?-1.f:1.f)*jek_matrix::minor3(a,c,i)/d;
 e->SetFloatArrayRegion(m,0,16,r);return JNI_TRUE;
}
JEK_MATRIX(void,mulVec___3F_3F)(JNIEnv* e,jclass,jfloatArray m,jfloatArray v){jek_matrix::apply(e,m,v,0);}
JEK_MATRIX(void,prj___3F_3F)(JNIEnv* e,jclass,jfloatArray m,jfloatArray v){jek_matrix::apply(e,m,v,1);}
JEK_MATRIX(void,rot___3F_3F)(JNIEnv* e,jclass,jfloatArray m,jfloatArray v){jek_matrix::apply(e,m,v,2);}
#undef JEK_MATRIX
