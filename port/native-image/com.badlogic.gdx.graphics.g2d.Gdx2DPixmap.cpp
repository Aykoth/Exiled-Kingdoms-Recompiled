#include <com.badlogic.gdx.graphics.g2d.Gdx2DPixmap.h>

//@line:279

	#include <gdx2d/gdx2d.h>
	#include <stdlib.h>
	 // JEK-057: read input through ordinary JNI copying; no critical pin during decoder allocation.
#include <cerrno>
#include <cstdint>
#include <climits>
#include <atomic>
extern "C" void jek055_image_alloc_note(const char*,size_t,int,int);
static std::atomic<unsigned> jek057_load_count{0};
static void jek057_throw(JNIEnv* env,const char* type,const char* text){
 if(!env->ExceptionCheck()){
  jclass ex=env->FindClass(type);
  if(ex){env->ThrowNew(ex,text);env->DeleteLocalRef(ex);}
 }
}
JNIEXPORT jobject JNICALL Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_load(JNIEnv* env, jclass clazz, jlongArray nativeData, jbyteArray buffer, jint offset, jint len) {
 (void)clazz;
 if(!buffer||!nativeData||offset<0||len<=0||offset>env->GetArrayLength(buffer)||len>env->GetArrayLength(buffer)-offset||env->GetArrayLength(nativeData)<4){
  jek057_throw(env,"java/lang/IllegalArgumentException","Invalid pixmap byte range");return nullptr;
 }
 const bool trace=jek057_load_count.fetch_add(1,std::memory_order_relaxed)<8;
 int prior=errno;errno=0;
 auto* compressed=static_cast<unsigned char*>(std::malloc(static_cast<size_t>(len)));
 int saved=errno;
 if(trace||!compressed)jek055_image_alloc_note("JNI-input-malloc",static_cast<size_t>(len),compressed!=nullptr,compressed?0:saved);
 errno=compressed?prior:saved;
 if(!compressed){jek057_throw(env,"java/lang/OutOfMemoryError","Native pixmap input allocation failed");return nullptr;}
 env->GetByteArrayRegion(buffer,offset,len,reinterpret_cast<jbyte*>(compressed));
 if(env->ExceptionCheck()){std::free(compressed);return nullptr;}
 if(trace)jek055_image_alloc_note("JNI-input-copy",static_cast<size_t>(len),1,0);
 gdx2d_pixmap* pixmap=gdx2d_load(compressed,static_cast<uint32_t>(len));
 std::free(compressed);
 if(trace||!pixmap)jek055_image_alloc_note("JNI-decode",static_cast<size_t>(len),pixmap!=nullptr,0);
 if(!pixmap)return nullptr;
 const uint64_t bytes=uint64_t(pixmap->width)*pixmap->height*gdx2d_bytes_per_pixel(pixmap->format);
 if(bytes==0||bytes>INT_MAX){gdx2d_free(pixmap);jek057_throw(env,"java/lang/IllegalArgumentException","Pixmap byte size unsupported");return nullptr;}
 jobject pixel_buffer=env->NewDirectByteBuffer((void*)pixmap->pixels,static_cast<jlong>(bytes));
 if(!pixel_buffer||env->ExceptionCheck()){gdx2d_free(pixmap);return nullptr;}
 jlong result[4]={reinterpret_cast<jlong>(pixmap),static_cast<jlong>(pixmap->width),static_cast<jlong>(pixmap->height),static_cast<jlong>(pixmap->format)};
 env->SetLongArrayRegion(nativeData,0,4,result);
 if(env->ExceptionCheck()){env->DeleteLocalRef(pixel_buffer);gdx2d_free(pixmap);return nullptr;}
 if(trace)jek055_image_alloc_note("JNI-result-publish",static_cast<size_t>(bytes),1,0);
 return pixel_buffer;
}

JNIEXPORT jobject JNICALL Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_newPixmap(JNIEnv* env, jclass clazz, jlongArray nativeData, jint width, jint height, jint format) {

//@line:303

		gdx2d_pixmap* pixmap = gdx2d_new(width, height, format);
		if(pixmap==0)
			return 0;

		jobject pixel_buffer = env->NewDirectByteBuffer((void*)pixmap->pixels, pixmap->width * pixmap->height * gdx2d_bytes_per_pixel(pixmap->format));
		jlong* p_native_data = (jlong*)env->GetPrimitiveArrayCritical(nativeData, 0);
		p_native_data[0] = (jlong)pixmap;
		p_native_data[1] = pixmap->width;
		p_native_data[2] = pixmap->height;
		p_native_data[3] = pixmap->format;
		env->ReleasePrimitiveArrayCritical(nativeData, p_native_data, 0);

		return pixel_buffer;
	 
}

JNIEXPORT void JNICALL Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_free(JNIEnv* env, jclass clazz, jlong pixmap) {


//@line:319

		gdx2d_free((gdx2d_pixmap*)pixmap);
	 

}

JNIEXPORT void JNICALL Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_clear(JNIEnv* env, jclass clazz, jlong pixmap, jint color) {


//@line:323

		gdx2d_clear((gdx2d_pixmap*)pixmap, color);
	 

}

JNIEXPORT void JNICALL Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_setPixel(JNIEnv* env, jclass clazz, jlong pixmap, jint x, jint y, jint color) {


//@line:327

		gdx2d_set_pixel((gdx2d_pixmap*)pixmap, x, y, color);
	 

}

JNIEXPORT jint JNICALL Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_getPixel(JNIEnv* env, jclass clazz, jlong pixmap, jint x, jint y) {


//@line:331

		return gdx2d_get_pixel((gdx2d_pixmap*)pixmap, x, y);
	 

}

JNIEXPORT void JNICALL Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_drawLine(JNIEnv* env, jclass clazz, jlong pixmap, jint x, jint y, jint x2, jint y2, jint color) {


//@line:335

		gdx2d_draw_line((gdx2d_pixmap*)pixmap, x, y, x2, y2, color);
	 

}

JNIEXPORT void JNICALL Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_drawRect(JNIEnv* env, jclass clazz, jlong pixmap, jint x, jint y, jint width, jint height, jint color) {


//@line:339

		gdx2d_draw_rect((gdx2d_pixmap*)pixmap, x, y, width, height, color);
	 

}

JNIEXPORT void JNICALL Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_drawCircle(JNIEnv* env, jclass clazz, jlong pixmap, jint x, jint y, jint radius, jint color) {


//@line:343

		gdx2d_draw_circle((gdx2d_pixmap*)pixmap, x, y, radius, color);
	 

}

JNIEXPORT void JNICALL Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_fillRect(JNIEnv* env, jclass clazz, jlong pixmap, jint x, jint y, jint width, jint height, jint color) {


//@line:347

		gdx2d_fill_rect((gdx2d_pixmap*)pixmap, x, y, width, height, color);
	 

}

JNIEXPORT void JNICALL Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_fillCircle(JNIEnv* env, jclass clazz, jlong pixmap, jint x, jint y, jint radius, jint color) {


//@line:351

		gdx2d_fill_circle((gdx2d_pixmap*)pixmap, x, y, radius, color);
	 

}

JNIEXPORT void JNICALL Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_fillTriangle(JNIEnv* env, jclass clazz, jlong pixmap, jint x1, jint y1, jint x2, jint y2, jint x3, jint y3, jint color) {


//@line:355

		gdx2d_fill_triangle((gdx2d_pixmap*)pixmap, x1, y1, x2, y2, x3, y3, color);
	 

}

JNIEXPORT void JNICALL Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_drawPixmap(JNIEnv* env, jclass clazz, jlong src, jlong dst, jint srcX, jint srcY, jint srcWidth, jint srcHeight, jint dstX, jint dstY, jint dstWidth, jint dstHeight) {


//@line:360

		gdx2d_draw_pixmap((gdx2d_pixmap*)src, (gdx2d_pixmap*)dst, srcX, srcY, srcWidth, srcHeight, dstX, dstY, dstWidth, dstHeight);
		 

}

JNIEXPORT void JNICALL Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_setBlend(JNIEnv* env, jclass clazz, jlong src, jint blend) {


//@line:364

		gdx2d_set_blend((gdx2d_pixmap*)src, blend);
	 

}

JNIEXPORT void JNICALL Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_setScale(JNIEnv* env, jclass clazz, jlong src, jint scale) {


//@line:368

		gdx2d_set_scale((gdx2d_pixmap*)src, scale);
	 

}

JNIEXPORT jstring JNICALL Java_com_badlogic_gdx_graphics_g2d_Gdx2DPixmap_getFailureReason(JNIEnv* env, jclass clazz) {


//@line:372

     return env->NewStringUTF(gdx2d_get_failure_reason());
	 

}

