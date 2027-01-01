import java.io.*;
import java.lang.reflect.*;
import java.net.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.*;

/**
 * Runs the normal game or the Sorrow mod, one after the other, in the same program. Each run gets its own copy of every class of
 * the game and of this port, so nothing of one game is left in the other. Only the screen, this class and the log stay.
 * The mod's files come from the player's own copy (sorrow-mod.zip beside the game); the game's own file is only read.
 */
public final class JekModes {
    public static final String FILE="sorrow-mod.zip";
    /** What is running now, and whether another run follows when it ends. */
    public static boolean sorrow,again,first=true;
    /** Sorrow stopped with an error; the title menu tells it once. */
    public static boolean problem;
    public static JekGlBridge screen;
    /** The enhanced art is opened once and then serves both games. */
    public static Boolean art;
    private static Path mod;
    /** The player's copy is the one from GOG (1.3.1175): then this port's own classes for it, in the folder gog of the program, are used. */
    private static boolean gog;
    private static final long GOG=0x116bab20L; // checksum of its main class; port/start_screen.hpp has the rest
    private JekModes(){}

    public static boolean installed(){return mod!=null&&mod.toFile().isFile();}
    public static void change(){sorrow=!sorrow;again=true;}

    public static void main(String[] args)throws Exception{
        String given=System.getProperty("jek.sorrow");
        if(given!=null)mod=Paths.get(given);
        else for(String part:System.getProperty("java.class.path").split(File.pathSeparator))
            if(part.endsWith("exiledkingdoms.exe"))mod=Paths.get(part.substring(0,part.length()-18)+FILE);
        try(InputStream in=JekModes.class.getClassLoader().getResourceAsStream("net/fdgames/ek/ExiledKingdoms.class")){
            CRC32 sum=new CRC32();sum.update(in.readAllBytes());gog=sum.getValue()==GOG;
        }
        screen=new JekGlBridge();
        try{
            do{
                again=false;boolean mine=sorrow;
                try(Classes c=new Classes(JekModes.class.getClassLoader(),sorrow?mod:null)){
                    HelloLts.mark(30,"MODE "+(sorrow?"Sorrow":"normal game"));
                    libraries();c.start(args);
                }catch(Throwable t){
                    Throwable why=t instanceof InvocationTargetException i&&i.getCause()!=null?i.getCause():t;
                    // A Sorrow file that does not work must not keep the player out of the normal game.
                    if(!mine&&!again){if(why instanceof Error e)throw e;throw why instanceof Exception e?e:new Exception(why);}
                    StringWriter w=new StringWriter();why.printStackTrace(new PrintWriter(w));HelloLts.mark(98,"MODE ended with an error, going on: "+w);
                    if(!again){sorrow=false;problem=true;}again=true;
                }
                first=false;
            }while(again);
        }finally{screen.close();}
    }
    /** Java lets only one set of classes use a native library. Ours keep nothing of the classes, so the next set may use them too. */
    private static void libraries()throws Exception{
        Field f=Class.forName("jdk.internal.loader.NativeLibraries").getDeclaredField("loadedLibraryNames");f.setAccessible(true);((Set<?>)f.get(null)).clear();
    }

    private static final class Classes extends ClassLoader implements Closeable {
        private static final Set<String> SHARED=Set.of("JekModes","JekGlBridge","HelloLts");
        private final ZipFile files;private final URL base;
        private Map<String,byte[]> changed=Map.of();
        Classes(ClassLoader parent,Path mod)throws IOException{
            super(parent);files=mod==null?null:new ZipFile(mod.toFile());base=mod==null?null:mod.toUri().toURL();
        }
        @SuppressWarnings("unchecked") void start(String[] args)throws Exception{
            long q=System.nanoTime();
            try{changed=(Map<String,byte[]>)loadClass("JekQuestPatch").getMethod("apply",ClassLoader.class).invoke(null,this);HelloLts.mark(30,"MODE quest care, ms="+(System.nanoTime()-q)/1_000_000);}
            catch(InvocationTargetException e){HelloLts.mark(30,"MODE no quest care: "+e.getCause());} // the game runs without it
            if(files!=null){
                long t=System.nanoTime();
                var all=new HashMap<>(changed);all.putAll((Map<String,byte[]>)loadClass("JekSorrowPatch").getMethod("apply",ClassLoader.class).invoke(null,this));changed=all;
                HelloLts.mark(30,"MODE Sorrow rules in "+changed.size()+" classes, ms="+(System.nanoTime()-t)/1_000_000);
            }
            loadClass("OriginalGameBootHost").getMethod("main",String[].class).invoke(null,(Object)args);
        }
        /** Java's own classes and the few shared ones come from outside; all else is this run's own copy. */
        private static boolean own(String name){
            if(SHARED.contains(name)||name.startsWith("java."))return false;
            return !name.startsWith("javax.")&&!name.startsWith("jdk.")&&!name.startsWith("sun.")&&!name.startsWith("com.sun.")&&!name.startsWith("org.w3c.")&&!name.startsWith("org.xml.");
        }
        @Override protected Class<?> loadClass(String name,boolean resolve)throws ClassNotFoundException{
            if(!own(name))return super.loadClass(name,resolve);
            synchronized(getClassLoadingLock(name)){
                Class<?> c=findLoadedClass(name);if(c!=null)return c;
                try(InputStream in=getResourceAsStream(name.replace('.','/')+".class")){
                    if(in==null)throw new ClassNotFoundException(name);
                    byte[] b=in.readAllBytes();return defineClass(name,b,0,b.length);
                }catch(IOException e){throw new ClassNotFoundException(name,e);}
            }
        }
        /** Classes never come from the mod's file, only pictures, maps and texts. */
        private ZipEntry entry(String name){return files==null||!name.startsWith("data/")?null:files.getEntry(name);}
        @Override public InputStream getResourceAsStream(String name){
            byte[] b=changed.get(name);if(b!=null)return new ByteArrayInputStream(b);
            ZipEntry e=entry(name);
            if(e!=null)try{return files.getInputStream(e);}catch(IOException x){throw new UncheckedIOException(x);}
            if(gog&&name.endsWith(".class")){InputStream i=getParent().getResourceAsStream("gog/"+name);if(i!=null)return i;}
            return getParent().getResourceAsStream(name);
        }
        @Override public URL getResource(String name){
            if(entry(name)!=null)try{return new URL("jar:"+base+"!/"+name);}catch(MalformedURLException e){throw new IllegalStateException(e);}
            return getParent().getResource(name);
        }
        @Override public void close()throws IOException{if(files!=null)files.close();}
    }
}
