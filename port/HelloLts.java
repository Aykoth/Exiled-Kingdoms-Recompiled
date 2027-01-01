import java.io.*;
import java.lang.reflect.*;
import java.net.*;
import java.util.*;
import java.util.jar.*;
public final class HelloLts {
 private static native int nativeMultiply(int a,int b);
 private static native void nativeCheckpoint(int n,String s);
 public static synchronized void mark(int n,String s){nativeCheckpoint(n,s);}
 static void append(File f)throws Exception {
  ClassLoader loader=HelloLts.class.getClassLoader();
  Field field=Class.forName("jdk.internal.loader.BuiltinClassLoader").getDeclaredField("ucp");
  field.setAccessible(true);Object path=field.get(loader);
  URL url=f.toURI().toURL();
  if(!Arrays.asList((URL[])path.getClass().getMethod("getURLs").invoke(path)).contains(url))
   path.getClass().getMethod("addURL",URL.class).invoke(path,url);
 }
 /** Saves, settings and trophies live beside the game: /download0 is emptied when the console restarts. What is still in the old place is brought along once. */
 static File saveFolder(File base,File old) {
  File user=new File(base,"user"),part=new File(base,"user.part");
  if(!user.isDirectory()&&old.isDirectory()) try {
   copy(old,part);if(!part.renameTo(user))throw new IOException("cannot rename "+part);
   mark(22,"SAVES brought along from "+old);
  }catch(Throwable e){mark(98,"SAVES not brought along from "+old+": "+e);}
  try {
   if(!user.isDirectory()&&!user.mkdirs())throw new IOException("cannot make the folder");
   File probe=new File(user,"write-test");
   try(FileOutputStream o=new FileOutputStream(probe)){o.write(1);}
   if(!probe.delete())throw new IOException("cannot delete "+probe);
   mark(22,"SAVES in "+user+" PASS");return user;
  }catch(Throwable e){mark(98,"SAVES cannot use "+user+", they will be lost at a restart: "+e);return old;}
 }
 static void copy(File from,File to)throws IOException {
  if(from.isDirectory()) {
   if(!to.isDirectory()&&!to.mkdirs())throw new IOException("cannot make "+to);
   String[] names=from.list();if(names==null)throw new IOException("cannot list "+from);
   for(String n:names)copy(new File(from,n),new File(to,n));
   return;
  }
  try(FileInputStream i=new FileInputStream(from);FileOutputStream o=new FileOutputStream(to)) {
   byte[] b=new byte[65536];for(int n;(n=i.read(b))>0;)o.write(b,0,n);
  }
 }
 public static int run() throws Exception {
  try {
   mark(1,"Java17 main-thread JNI entry");
   if(Runtime.version().feature()!=17||nativeMultiply(6,7)!=42)throw new AssertionError("Java 17 JNI");
   File game=new File("/data/ek-java/exiledkingdoms.exe");
   try(JarFile j=new JarFile(game)) {
    if(j.getJarEntry("net/fdgames/ek/ExiledKingdoms.class")==null)throw new IOException("Original game class absent");
    if(j.getJarEntry("com/badlogic/gdx/utils/GdxNativesLoader.class")==null)throw new IOException("Original libGDX absent");
    mark(19,"BYOA archive open PASS");
   }
   append(game);append(new File("/app0/assets/java17/extra/jek-game-boot-078.jar"));
   mark(21,"Original game and adapter classpaths registered");
   Class<?> c=Class.forName("OriginalGameBootHost",true,HelloLts.class.getClassLoader());
   c.getMethod("main",String[].class).invoke(null,(Object)new String[]{saveFolder(new File("/data/ek-java"),new File("/download0/jek053-user")).getPath()});
   mark(29,"Original game session ended normally");return 17;
  }catch(Throwable t){
   if(t instanceof InvocationTargetException && t.getCause()!=null)t=t.getCause();
   StringWriter sw=new StringWriter();t.printStackTrace(new PrintWriter(sw));mark(98,"GAME BOOT FAIL "+t);mark(99,sw.toString());
   if(t instanceof Exception)throw (Exception)t;if(t instanceof Error)throw (Error)t;throw new RuntimeException(t);
  }
 }
}
