import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Music$OnCompletionListener;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;

/** The game's music and effects, played by audio.inc. A file that cannot be decoded is silent and named in the log. */
final class JekAudio {
    static String open(){return nOpen();}
    static float peak(){return nPeak();}
    static void close(){nClose();}
    private static final java.util.Set<Integer> loaded=new java.util.HashSet<>();
    private static void free(int id){if(loaded.remove(id))nFree(id);}
    /** Before the other game starts: every sound goes, the sound device stays. */
    static void release(){for(int id:loaded)nFree(id);loaded.clear();}
    private static int load(FileHandle f,boolean stream){
        int id=nLoad(f.readBytes(),stream);if(id!=0)loaded.add(id);else OriginalGameBootHost.log("cannot decode sound "+f.path());return id;
    }
    static final class Effect implements Sound {
        private final int id;
        Effect(FileHandle f){id=load(f,false);}
        public long play(){return play(1);}
        public long play(float v){return play(v,1,0);}
        public long play(float v,float pitch,float pan){return nPlay(id,v,pitch,pan,false);}
        public long loop(){return loop(1);}
        public long loop(float v){return loop(v,1,0);}
        public long loop(float v,float pitch,float pan){return nPlay(id,v,pitch,pan,true);}
        public void stop(){nSet(id,0,0,0);}
        public void pause(){nSet(id,0,1,0);}
        public void resume(){nSet(id,0,2,0);}
        public void dispose(){free(id);}
        private void one(long h,int what,float v){if(h>0)nSet(id,h,what,v);}
        public void stop(long h){one(h,0,0);}
        public void pause(long h){one(h,1,0);}
        public void resume(long h){one(h,2,0);}
        public void setLooping(long h,boolean on){one(h,6,on?1:0);}
        public void setPitch(long h,float p){one(h,4,p);}
        public void setVolume(long h,float v){one(h,3,v);}
        public void setPan(long h,float pan,float v){one(h,5,pan);one(h,3,v);}
    }
    static final class Track implements Music {
        private int id;private final FileHandle file;private long voice;private boolean paused,loop;private float volume=1,pan;private final String name;
        Track(FileHandle f){id=load(f,true);file=f;name=f.name();}
        private void set(int what,float v){if(voice!=0)nSet(id,voice,what,v);}
        public void play(){
            if(voice!=0&&nActive(voice)){if(paused){paused=false;set(2,0);}return;}
            if(id==0)id=load(file,true);
            paused=false;voice=nPlay(id,volume,1,pan,loop);OriginalGameBootHost.log("music "+name+(voice==0?" not started":""));
        }
        public void pause(){if(voice!=0){paused=true;set(1,0);}}
        /** The game stops a tune and forgets it without releasing it, so its file is given back here; play() reads it again. */
        public void stop(){set(0,0);paused=false;dispose();}
        public boolean isPlaying(){return voice!=0&&!paused&&nActive(voice);}
        public void setLooping(boolean on){loop=on;set(6,on?1:0);}
        public boolean isLooping(){return loop;}
        public void setVolume(float v){volume=v;set(3,v);}
        public float getVolume(){return volume;}
        public void setPan(float p,float v){pan=p;set(5,p);setVolume(v);}
        public void setPosition(float s){} // the game never seeks
        public float getPosition(){return 0;}
        public void dispose(){voice=0;if(id!=0)free(id);id=0;}
        public void setOnCompletionListener(Music$OnCompletionListener l){} // nor waits for an end
    }
    private static native String nOpen();
    private static native int nLoad(byte[] data,boolean stream);
    private static native void nFree(int id);
    private static native long nPlay(int id,float volume,float pitch,float pan,boolean loop);
    private static native void nSet(int id,long handle,int what,float value);
    private static native boolean nActive(long handle);
    private static native float nPeak();
    private static native void nClose();
    private JekAudio(){}
}
