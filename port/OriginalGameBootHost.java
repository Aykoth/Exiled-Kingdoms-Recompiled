// Generic host compatibility probe using the user's original archive in place.
// No original data is repackaged. Unimplemented platform or entitlement calls fail closed.
import com.badlogic.gdx.*;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.*;
import java.io.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import net.fdgames.ek.ExiledKingdoms;
import net.fdgames.ek.IPlatformResolver;
public final class OriginalGameBootHost {
 static void log(String s){HelloLts.mark(30,"BOOT "+s);}
 static boolean traceCreate=false;
 static int serviceTraceCount=0;
 static <T>T proxy(Class<T> c,InvocationHandler h){return c.cast(Proxy.newProxyInstance(c.getClassLoader(),new Class<?>[]{c},(p,m,a)->{
  if(m.getDeclaringClass()==Object.class)return switch(m.getName()){case "toString"->"BYOA host "+c.getSimpleName();case "hashCode"->System.identityHashCode(p);case "equals"->p==a[0];default->throw new UnsupportedOperationException(m.getName());};
  if(!(traceCreate && serviceTraceCount<32))return h.invoke(p,m,a==null?new Object[0]:a);
  String name=c.getSimpleName()+"."+m.getName();
  {
   ++serviceTraceCount;
   String detail=(c==com.badlogic.gdx.Files.class && a!=null && a.length>0 && a[0] instanceof String path)?" path="+path:"";
   HelloLts.mark(31,"SERVICE ENTER "+name+detail);
  }
  Object result=h.invoke(p,m,a==null?new Object[0]:a);
  HelloLts.mark(31,"SERVICE RETURN "+name);
  return result;
 }));}
 static UnsupportedOperationException unsupported(Method m){return new UnsupportedOperationException("Unimplemented service: "+m.getDeclaringClass().getSimpleName()+"."+m.getName());}
 static Object enumNamed(Method m,String name){for(Object e:m.getReturnType().getEnumConstants())if(((Enum<?>)e).name().equals(name))return e;throw unsupported(m);}
 static String screenName(Game g)throws Exception{Field f=Game.class.getDeclaredField("screen");f.setAccessible(true);Object v=f.get(g);return v==null?"none":v.getClass().getName();}
 static class Internal extends FileHandle{
  Internal(String path){super(path,com.badlogic.gdx.Files$FileType.b);}
  // The tips name the mouse and keys; the game's own file stays as it is.
  @Override public String readString(String charset){String s=super.readString(charset);return path().equals("data/ui/strings/texts.txt")?JekHints.texts(s):JekQuests.text(path(),s);}
  @Override public java.io.Reader reader(String charset){String s=JekQuests.map(path());return s==null?super.reader(charset):new java.io.StringReader(s);}
 }
 /** The console shows no cursor; the PC version shows the game's own. */
 static final class HostCursor implements Cursor{
  final int id;
  HostCursor(Object[] a){var p=(com.badlogic.gdx.graphics.Pixmap)a[0];id=JekDesk.PC?JekPad.nCursor(p.getPixels(),p.getWidth(),p.getHeight(),(Integer)a[1],(Integer)a[2]):-1;}
  public void dispose(){}
 }
 static volatile boolean exitRequested;
 static final List<Runnable> posted=new ArrayList<>();
 static final List<LifecycleListener> lifecycle=new ArrayList<>();
 static void runPosted(){
  Runnable[] now;synchronized(posted){if(posted.isEmpty())return;now=posted.toArray(new Runnable[0]);posted.clear();}
  for(Runnable x:now)x.run();
 }
 static Throwable stop(String what,Runnable step,Throwable earlier){
  try{step.run();log("shutdown "+what+" PASS");return earlier;}
  catch(Throwable t){StringWriter w=new StringWriter();t.printStackTrace(new PrintWriter(w));HelloLts.mark(99,"shutdown "+what+" FAIL "+w);return earlier==null?t:earlier;}
 }
 /** A Sorrow save has places and things that the normal game does not know, so the two never see each other's saves. */
 static String sorrowPath(String path){
  String p=Paths.get(path).normalize().toString().replace(File.separatorChar,'/');
  return p.equals("data/saves")||p.startsWith("data/saves/")?"data/saves-sorrow"+p.substring(10):path;
 }
 public static void main(String[] args)throws Exception{
  if(args.length!=1)throw new IllegalArgumentException("isolated writable directory required");
  Path root=Paths.get(args[0]).toAbsolutePath().normalize();java.nio.file.Files.createDirectories(root);
  JekCheats.installGuards();JekScale.install();
  final boolean sorrow=JekModes.sorrow;
  log("native gdx64 load");
  System.loadLibrary("gdx64");System.loadLibrary("jekglbridge");Class<?> c=Class.forName("com.badlogic.gdx.utils.GdxNativesLoader");
  Field loaded=c.getDeclaredField("b");loaded.setAccessible(true);loaded.setBoolean(null,true);
  final JekGlBridge context=JekModes.screen;{
   int scale=GdxGlDispatch.nOutputScale(),w=context.drawableWidth()/scale,h=context.drawableHeight()/scale;log("context "+context.version()+" "+w+"x"+h+" output scale "+scale);
   JekDisplay.init(root,scale);JekDisplay.size=w*scale+" x "+h*scale;JekArtShader.enabled=scale>1;
   GdxGlDispatch dispatch=new GdxGlDispatch();GL30 gl=dispatch.gl();Gdx.gl=Gdx.gl20=gl;Gdx.gl30=gl;
   GdxCoreShaderBootstrap.install();
   String pack=System.getProperty("jek.art");
   if(pack==null)for(String part:System.getProperty("java.class.path").split(File.pathSeparator))if(part.endsWith("exiledkingdoms.exe"))pack=part.substring(0,part.length()-18)+"enhanced-art.pak";
   if(pack!=null)JekDisplay.openArt(Paths.get(pack));
   final long[] frameId={0};final int[] level={Application.LOG_INFO};final String[] clipboard={""};final float[] delta={1f/60};final int[] fps={60};final ApplicationListener[] listener={null};
   Gdx.graphics=proxy(Graphics.class,(p,m,a)->switch(m.getName()){
    case "getWidth","getBackBufferWidth"->w;
    case "getHeight","getBackBufferHeight"->h;
    case "getDeltaTime","getRawDeltaTime"->delta[0];
    case "getFrameId"->frameId[0];
    case "getFramesPerSecond"->fps[0];
    case "getPpiX","getPpiY"->96f;
    case "getType"->enumNamed(m,"LWJGL");
    case "getDensity"->1f;
    case "getSafeInsetLeft","getSafeInsetRight","getSafeInsetTop","getSafeInsetBottom"->0;
    case "isGL30Available"->true;
    case "getGL20","getGL30"->gl;
    case "newCursor"->new HostCursor(a);
    case "setCursor"->{if(a[0] instanceof HostCursor k)JekInput.cursor(k.id);yield null;}
    case "setSystemCursor"->null;
    case "isFullscreen","supportsDisplayModeChange","supportsExtension"->false; // optional extensions not exposed by narrow compatibility adapter
    case "isContinuousRendering"->true;
    case "requestRendering","setContinuousRendering"->null;
    default->throw unsupported(m);
   });
   Gdx.files=proxy(com.badlogic.gdx.Files.class,(p,m,a)->{
    String n=m.getName();
    if(n.equals("isLocalStorageAvailable")||n.equals("isExternalStorageAvailable"))return true;
    if(n.equals("getLocalStoragePath")||n.equals("getExternalStoragePath"))return root.toString()+File.separator;
    if(n.equals("internal")||n.equals("classpath")||(n.equals("getFileHandle")&&a.length==2&&((Enum<?>)a[1]).name().equals("Internal"))){
     String path=(String)a[0];Path rel=Paths.get(path).normalize();if(rel.isAbsolute()||rel.startsWith(".."))throw new IllegalArgumentException("invalid internal path");
     return new Internal(rel.toString());
    }
    if(n.equals("local")||n.equals("external")||(n.equals("getFileHandle")&&a.length==2&&Set.of("Local","External").contains(((Enum<?>)a[1]).name()))){
     Path target=root.resolve(sorrow?sorrowPath((String)a[0]):(String)a[0]).normalize();if(!target.startsWith(root))throw new IllegalArgumentException("external path outside test root");
     return new FileHandle(target.toFile());
    }
    throw unsupported(m);
   });
   com.badlogic.gdx.graphics.g2d.JekSprites.on=true;
   if(JekModes.first)log("controller "+JekPad.open());
   final JekInput input=new JekInput(w,h);Gdx.input=input;
   com.badlogic.gdx.controllers.Controllers.preferredManager="JekControllers";
   Gdx.app=proxy(Application.class,(p,m,a)->switch(m.getName()){
    case "getApplicationListener"->listener[0];
    case "getClipboard"->proxy(com.badlogic.gdx.utils.Clipboard.class,(q,cm,ca)->switch(cm.getName()){
     case "getContents"->clipboard[0];
     case "setContents"->{clipboard[0]=(String)ca[0];yield null;}
     case "hasContents"->!clipboard[0].isEmpty();
     default->throw unsupported(cm);
    });
    case "getGraphics"->Gdx.graphics;case "getFiles"->Gdx.files;case "getInput"->Gdx.input;case "getAudio"->Gdx.audio;
    case "getType"->enumNamed(m,"Desktop");case "getVersion"->1;
    case "getJavaHeap"->Runtime.getRuntime().totalMemory()-Runtime.getRuntime().freeMemory();
    case "setLogLevel"->{level[0]=(Integer)a[0];yield null;}case "getLogLevel"->level[0];
    case "log","debug","error"->{
     String text=a[0]+": "+a[1];
     if(a.length>2&&a[2] instanceof Throwable t){StringWriter sw=new StringWriter();t.printStackTrace(new PrintWriter(sw));text+="\n"+sw;}
     log(text);yield null;
    }
    case "postRunnable"->{synchronized(posted){posted.add((Runnable)a[0]);}yield null;}
    case "addLifecycleListener"->{synchronized(lifecycle){lifecycle.add((LifecycleListener)a[0]);}yield null;}
    case "removeLifecycleListener"->{synchronized(lifecycle){lifecycle.remove(a[0]);}yield null;}
    case "exit"->{log("game requested exit");exitRequested=true;yield null;}
    default->throw unsupported(m);
   });
   if(JekModes.first)log("sound "+JekAudio.open());
   Gdx.audio=proxy(Audio.class,(p,m,a)->switch(m.getName()){
    case "newSound"->new JekAudio.Effect((FileHandle)a[0]);
    case "newMusic"->new JekAudio.Track((FileHandle)a[0]);
    default->throw unsupported(m);
   });
   // Offline: links do nothing and requests report a network failure to the game's own handler.
   Gdx.net=proxy(Net.class,(p,m,a)->switch(m.getName()){
    case "openURI"->false;
    case "sendHttpRequest"->{if(a[1]!=null)((Net$HttpResponseListener)a[1]).failed(new java.net.UnknownHostException("offline"));yield null;}
    case "cancelHttpRequest"->null;
    default->throw unsupported(m);
   });
   IPlatformResolver resolver=proxy(IPlatformResolver.class,(p,m,a)->switch(m.getName()){
    case "m"->"BYOA-PS5-BOOT";
    // The original desktop resolver returns the UI language here.
    case "o"->Locale.getDefault().getLanguage().toLowerCase(Locale.ROOT);
    // Steam is not running on this platform. These follow the original desktop
    // resolver when SteamAPI is absent: connect and callbacks do nothing.
    case "a"->{
     if(a.length==0)yield JekTrophies.checking;
     if(a.length==1&&a[0] instanceof String id)JekTrophies.unlock(id);
     yield null;}
    case "b"->{log("Steam services unavailable; continuing offline");yield null;}
    // Empty or constant in the original desktop resolver.
    case "c","d","e","f","g","h","i","j","k","q","r","s","t","u","w","x"->null;
    case "p","v","y"->false;
    case "n"->1000;
    case "C"->new com.badlogic.gdx.math.Rectangle();
    default->throw unsupported(m); // device id, purchase and licence services stay unimplemented
   });
   JekGdx.init();JekCheats.init(root);JekTrophies.init(root,sorrow);
   log("original game constructor ENTER");
   ExiledKingdoms game=new ExiledKingdoms(resolver);listener[0]=game;
   log("original game constructor PASS");
   Runtime runtime=Runtime.getRuntime();
   HelloLts.mark(33,"HEAP before create used="+(runtime.totalMemory()-runtime.freeMemory())+" committed="+runtime.totalMemory()+" max="+runtime.maxMemory());
   log("original game create ENTER");
   traceCreate=true;
   dispatch.traceCreate(true);
   try{game.create();}finally{traceCreate=false;dispatch.traceCreate(false);}
   log("original game create PASS");
   HelloLts.mark(33,"HEAP after create used="+(runtime.totalMemory()-runtime.freeMemory())+" committed="+runtime.totalMemory());
   final int[] stats=new int[3];long renderTime=0,presentTime=0,glTime=0,drawsIn=0,drawsOut=0;
   log("original game first render ENTER");game.render();int err=gl.glGetError();if(err!=0)throw new IllegalStateException("GL error "+err);
   GdxGlDispatch.nEndFrame(stats);context.present();log("original game first presentation PASS");
   log("Original game graphics calls: "+dispatch.calls());
   final com.badlogic.gdx.graphics.g2d.SpriteBatch overlay=new com.badlogic.gdx.graphics.g2d.SpriteBatch(8);
   Throwable failure=null;String screen="";int glErrors=0,frames=0,reported=0;long worst=0;
   long start=System.nanoTime(),last=start,window=start;
   try{
    while(!exitRequested){
     long now=System.nanoTime(),elapsed=now-last;last=now;
     delta[0]=Math.min(0.1f,elapsed/1e9f);if(elapsed>worst)worst=elapsed;
     ++frameId[0];++frames;
     String current=screenName(game);
     if(!current.equals(screen)){log("startup frame "+frameId[0]+" screen "+screen+" -> "+current+" ms="+(now-start)/1_000_000);screen=current;JekHints.repairItems();JekQuests.repair();}
     JekScale.playing=screen.equals("net.fdgames.a.a");
     input.frame(delta[0],screen.equals("net.fdgames.a.a"));
     if(input.quitRequested()){JekModes.again=false;exitRequested=true;}
     JekPadFont.install();
     runPosted();
     JekLevel.frame();
     JekTrophies.frame(screen.equals("net.fdgames.a.a"),now);
     JekCheats.frame(screen.equals("net.fdgames.a.a"));
     JekQuests.frame(screen.equals("net.fdgames.a.a"));
     long drawing=System.nanoTime();game.render();renderTime+=System.nanoTime()-drawing;
     if(input.focus.active()){
      gl.glViewport(0,0,w,h);gl.glDisable(GL20.GL_SCISSOR_TEST);
      overlay.begin();input.focus.draw(overlay,h,now);overlay.end();
     }
     if(!JekTrophies.toShow.isEmpty()||JekMenu.toasting()){gl.glViewport(0,0,w,h);gl.glDisable(GL20.GL_SCISSOR_TEST);JekMenu.drawToast(overlay,w,h,now);}
     for(int e;(e=gl.glGetError())!=0&&glErrors<40;glErrors++)log("startup frame "+frameId[0]+" GL error 0x"+Integer.toHexString(e)+" screen="+screen);
     GdxGlDispatch.nEndFrame(stats);drawsIn+=stats[0];drawsOut+=stats[1];glTime+=stats[2];
     long showing=System.nanoTime();context.present();presentTime+=System.nanoTime()-showing;JekDisplay.frame();
     if(JekMenu.leaving>0&&--JekMenu.leaving==0){JekModes.change();exitRequested=true;}
     long spent=System.nanoTime()-now;
     if(JekDesk.ON){if(spent<8_000_000L)Thread.sleep((9_000_000L-spent)/1_000_000L);} // the screen sets the pace, 60 or 90; this only holds a hidden window
     else if(spent<15_000_000L)Thread.sleep((16_000_000L-spent)/1_000_000L);
     if(now-window>=1_000_000_000L){
      fps[0]=(int)Math.round(frames*1e9/(now-window));
      if(reported<10||reported%10==0)log("startup frame "+frameId[0]+" fps="+fps[0]+" worst_ms="+worst/1_000_000+JekDisplay.artState()+" heap="+(runtime.totalMemory()-runtime.freeMemory())/1024+"K/"+runtime.totalMemory()/1024+"K render_ms="+renderTime/frames/100_000/10f+" present_ms="+presentTime/frames/100_000/10f+" merge_ms="+glTime/frames/100/10f+" draws="+drawsIn/frames+">"+drawsOut/frames+" sound_peak="+Math.round(JekAudio.peak()*100)+"% pad="+(JekPad.state[0]&1)+" screen="+screen);
      ++reported;frames=0;renderTime=presentTime=glTime=drawsIn=drawsOut=0;worst=0;window=now;
     }
    }
    log("original game loop ended frames="+frameId[0]);
   }catch(Throwable t){
    failure=t;StringWriter sw=new StringWriter();t.printStackTrace(new PrintWriter(sw));HelloLts.mark(98,"GAME LOOP FAIL frame="+frameId[0]+" screen="+screen+" "+sw);
   }
   failure=stop("game pause",game::pause,failure);
   LifecycleListener[] ends;synchronized(lifecycle){ends=lifecycle.toArray(new LifecycleListener[0]);}
   for(LifecycleListener l:ends)failure=stop("lifecycle",()->{l.pause();l.dispose();},failure);
   failure=stop("game dispose",game::dispose,failure);
   if(JekModes.again||sorrow&&failure!=null){stop("sounds",JekAudio::release,null);stop("graphics",dispatch::release,null);}
   else{stop("sound",JekAudio::close,null);stop("controller",JekPad::close,null);}
   if(failure instanceof Exception x)throw x;
   if(failure instanceof Error x)throw x;
  }
 }
}
