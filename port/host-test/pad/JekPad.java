import java.io.*;import java.nio.*;import java.nio.file.*;import java.util.*;
/** Host-only pad: replays commands from the FIFO-like file named by -Djek.script. */
final class JekPad {
 static final int CONNECTED=1,QUIT=2,KEYBOARD=4,TEXT_DONE=8;
 static final int CROSS=0,CIRCLE=1,SQUARE=2,TRIANGLE=3,TOUCHPAD=4,OPTIONS=6,L3=7,R3=8,L1=9,R1=10,UP=11,DOWN=12,LEFT=13,RIGHT=14,L2=15,R2=16;
 static final int[] state=new int[8];
 static final ArrayDeque<String> q=new ArrayDeque<>();static long at=0;static int hold=0,tick=0;static String text="";
 private static com.badlogic.gdx.scenes.scene2d.Actor named(com.badlogic.gdx.scenes.scene2d.Group g,String t){Object[] a=g.getChildren().a;for(int i=g.getChildren().b-1;i>=0;i--){if(!((com.badlogic.gdx.scenes.scene2d.Actor)a[i]).isVisible())continue;if(a[i] instanceof com.badlogic.gdx.scenes.scene2d.ui.TextButton b&&b.getText().toString().trim().equalsIgnoreCase(t.trim()))return b;if(a[i] instanceof com.badlogic.gdx.scenes.scene2d.Group h){var r=named(h,t);if(r!=null)return r;}}return null;}
 private static String buttons(com.badlogic.gdx.scenes.scene2d.Group g,int depth){String o="";Object[] a=g.getChildren().a;for(int i=0;i<g.getChildren().b;i++){if(!((com.badlogic.gdx.scenes.scene2d.Actor)a[i]).isVisible())continue;if(a[i] instanceof com.badlogic.gdx.scenes.scene2d.ui.TextButton b)o+="["+b.getText().toString().replace('\n',' ')+"]";else if(a[i] instanceof com.badlogic.gdx.scenes.scene2d.Group h)o+=buttons(h,depth+1);}return o;}
 static String open(){if(System.getenv("JEK_NOMERGE")!=null){GdxGlDispatch.nMergeDraws(false);com.badlogic.gdx.graphics.g2d.JekSprites.on=false;}state[0]=1;return "scripted";}
 static void poll(){
  state[0]=1;tick++;
  try{File f=new File(System.getProperty("jek.script"));if(tick%10==0&&f.length()>at){try(RandomAccessFile r=new RandomAccessFile(f,"r")){r.seek(at);String l;while((l=r.readLine())!=null)q.add(l);at=r.getFilePointer();}}}catch(IOException e){}
  if(hold>0){hold--;return;}
  for(int i=1;i<8;i++)state[i]=0;
  String l=q.poll();if(l==null)return;String[] p=l.trim().split(" ");
  switch(p[0]){
   case "wait":hold=Integer.parseInt(p[1]);break;
   case "press":state[1]=1<<Integer.parseInt(p[1]);hold=p.length>2?Integer.parseInt(p[2]):4;break;
   case "go":net.fdgames.GameWorld.GameData.a().NewArea=new net.fdgames.TiledMap.Objects.Transition(p[1],Integer.parseInt(p[2]));break;
   case "learn":{var pl=net.fdgames.GameWorld.GameData.a().player;for(String k:p[1].split(","))pl.sheet.skillSet.d(k.replace('_',' '));
     try{var bag=net.fdgames.GameWorld.GameData.a().backpack;int[] ids={5000,5001,5002,5004,5007};for(int i=0;i<5;i++){bag.a(ids[i]);int at=-1;for(int k=0;k<20;k++)if(bag.h(k).itemID==ids[i]){at=k;break;}
      for(String n:new String[]{"quickSlot"+(i+1),"quickSlotOrigin"+(i+1)}){var q=net.fdgames.GameEntities.Final.Player.class.getDeclaredField(n);q.setAccessible(true);q.setInt(pl,n.contains("Origin")?1:at);}}
     }catch(Exception e){e.printStackTrace(System.out);}
     try{int i=0;for(String k:p[1].split(",")){var q=net.fdgames.GameEntities.Final.Player.class.getDeclaredField("activeSkill_"+(++i));q.setAccessible(true);q.set(pl,k.replace("_"," "));}}catch(Exception e){e.printStackTrace(System.out);}net.fdgames.UI.P.a().n();net.fdgames.UI.P.a().o();}break;
   case "both":state[1]=1<<Integer.parseInt(p[1])|1<<Integer.parseInt(p[2]);hold=6;break;
   case "stick":for(int i=0;i<4;i++)state[2+i]=(int)(32767*Float.parseFloat(p[1+i]));hold=Integer.parseInt(p[5]);break;
   case "text":text=p[1];state[0]|=8;break;
   case "click":{var st=com.badlogic.gdx.Gdx.input.getInputProcessor() instanceof com.badlogic.gdx.scenes.scene2d.Stage t?t:net.fdgames.UI.P.a().l();var b=named(st.getRoot(),l.trim().substring(6));
     if(b==null){System.out.println("NO BUTTON "+l);break;}var v=b.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(b.getWidth()/2,b.getHeight()/2));v=st.stageToScreenCoordinates(v);st.touchDown((int)v.b,(int)v.c,0,0);st.touchUp((int)v.b,(int)v.c,0,0);break;}
   case "close":{var st=net.fdgames.UI.P.a().l();Object[] a=st.getRoot().getChildren().a;for(int i=st.getRoot().getChildren().b-1;i>=0;i--)if(a[i] instanceof com.badlogic.gdx.scenes.scene2d.ui.Window w&&w.isVisible()){
     for(String t:new String[]{"Back to Game","Back","Exit","Cancel","No","OK"}){var b=named(w,t);if(b==null)continue;var v=st.stageToScreenCoordinates(b.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(b.getWidth()/2,b.getHeight()/2)));st.touchDown((int)v.b,(int)v.c,0,0);st.touchUp((int)v.b,(int)v.c,0,0);break;}break;}break;}
   case "win":{var st=com.badlogic.gdx.Gdx.input.getInputProcessor() instanceof com.badlogic.gdx.scenes.scene2d.Stage t?t:null;try{if(net.fdgames.UI.P.a().l()!=null)st=st==null?net.fdgames.UI.P.a().l():st;}catch(RuntimeException e){}
     StringBuilder o=new StringBuilder("WIN "+(p.length>1?p[1]:"")+":");if(st!=null){Object[] a=st.getRoot().getChildren().a;for(int i=0;i<st.getRoot().getChildren().b;i++)if(a[i] instanceof com.badlogic.gdx.scenes.scene2d.ui.Window w&&w.isVisible())o.append(" ").append(w.getClass().getName()).append(buttons(w,0));}
     try{o.append(" map="+net.fdgames.UI.P.a().d());}catch(RuntimeException e){}System.out.println(o);break;}
   case "quit":state[0]|=2;break;
   case "hit":hit(Integer.parseInt(p[1]));break;
   case "xp":net.fdgames.GameWorld.GameData.a().player.j(Integer.parseInt(p[1]));break;
   case "crate":{var pl=net.fdgames.GameWorld.GameData.a().player;for(var c:net.fdgames.GameLevel.GameLevelData.h()){int n=0;for(int i=0;i<20;i++)if(c.items.h(i).itemID!=0)n++;System.out.println("CRATE "+c.name+" at "+c.x+","+c.y+" player "+pl.x+","+pl.y+" items="+n+" gold="+c.gold);}
     for(var c:net.fdgames.GameLevel.GameLevelData.h()){c.items.a(5000);c.items.a(5001);pl.x=c.x+30;pl.y=c.y+30;break;}}break;
   case "cam":try{for(var f:net.fdgames.Render.GameLevelRenderer.class.getDeclaredFields())if(f.getType()==com.badlogic.gdx.graphics.OrthographicCamera.class){f.setAccessible(true);var c=(com.badlogic.gdx.graphics.OrthographicCamera)f.get(net.fdgames.Render.GameLevelRenderer.d());System.out.println("CAM zoom="+c.zoom+" view="+c.viewportWidth+"x"+c.viewportHeight+" pos="+c.position);}}catch(Exception e){e.printStackTrace(System.out);}break;
   case "shop":{var sh=net.fdgames.GameLevel.GameLevel.b();System.out.println("SHOPS "+sh.size());if(!sh.isEmpty()){((com.badlogic.gdx.scenes.scene2d.Actor)net.fdgames.UI.P.a().g).setVisible(false);net.fdgames.UI.P.a().a((net.fdgames.GameEntities.Helpers.Shop)sh.get(Integer.parseInt(p[1])));}break;}
   case "chest":{Object v=p.length>1?net.fdgames.GameLevel.GameLevelData.h().get(0):net.fdgames.GameWorld.GameData.a().j("vault");if(p.length>1){var it=net.fdgames.GameLevel.GameLevelData.h().get(0).items;it.a(5000);it.a(5001);it.a(301);}else for(var m:v.getClass().getMethods())if(m.getReturnType()==net.fdgames.GameEntities.Helpers.Items.class&&m.getParameterCount()==0)try{var it=(net.fdgames.GameEntities.Helpers.Items)m.invoke(v);it.a(5000);it.a(5001);it.a(301);break;}catch(Exception e){System.out.println(e);}
     try{Object w=net.fdgames.UI.P.a().g;for(var m:w.getClass().getMethods())if(m.getName().equals("a")&&m.getParameterCount()==2&&m.getParameterTypes()[1]==net.fdgames.GameEntities.Helpers.Lootable.class)m.invoke(w,1,v);}catch(Exception e){e.printStackTrace(System.out);}break;}
   case "join":{var ns=net.fdgames.GameLevel.GameLevelData.g();for(var n:ns)System.out.println("NPC "+n.spawn_id+" "+n.aa());if(!ns.isEmpty())net.fdgames.GameWorld.GameData.a().party.a((net.fdgames.GameEntities.Final.NPC)ns.get(p.length>1?Integer.parseInt(p[1]):0));break;}
   case "gold":try{var pl=net.fdgames.GameWorld.GameData.a().player;var g=pl.getClass().getDeclaredField("gold");g.setAccessible(true);g.setInt(pl,Integer.parseInt(p[1]));}catch(Exception e){System.out.println(e);}break;
   case "bag":{var pl=net.fdgames.GameWorld.GameData.a();String o="BAG gold="+pl.player.Y();for(int i=0;i<20;i++)if(pl.backpack.h(i).itemID!=0)o+=" "+i+":"+pl.backpack.h(i).itemID+"x"+pl.backpack.h(i).units;for(int i=0;i<5;i++)o+=" q"+i+"="+pl.player.q(i);System.out.println(o);break;}
   case "kill":{int k=0;for(var n:new java.util.ArrayList<>(net.fdgames.GameLevel.GameLevelData.g()))try{
     var lt=n.getClass().getDeclaredField("lootTable");lt.setAccessible(true);System.out.println("NPC "+n.aa()+" hp="+n.sheet.s()+" table="+lt.get(n));
     if(k++<3){lt.set(n,p.length>1?p[1]:"goblins_lannegar");hitOn(n,100000);}}catch(Exception e){e.printStackTrace(System.out);}}break;
   case "report":net.fdgames.b.a.a("test");break;
   case "drain":{var pl=net.fdgames.GameWorld.GameData.a().player;pl.usedRecover=2;pl.sheet.stats.missingMana=9;pl.sheet.skillSet.d("whirlwind");pl.sheet.skillSet.e("whirlwind");}break;

   case "state":{var pl=net.fdgames.GameWorld.GameData.a().player;int n=0;String tables="";for(var c:net.fdgames.GameLevel.GameLevelData.h()){tables+=c.loot_table+"/";for(int i=0;i<20;i++)if(c.items.h(i).itemID!=0)n++;}
     System.out.println("STATE usedRecover="+pl.usedRecover+" missingMana="+pl.sheet.stats.missingMana+" cooldown="+pl.sheet.skillSet.i("whirlwind")+" containerItems="+n+" tables="+tables);}break;
   case "info":info();break;
   case "cheat":JekCheats.next(Integer.parseInt(p[1]));break;
   case "bags":for(var b:net.fdgames.GameLevel.GameLevelData.e()){String o="BAGS "+b.x+","+b.y+" gold="+b.e()+" gone="+b.destroy;for(int i=0;i<20;i++)if(b.d().h(i).itemID!=0)o+=" "+b.d().h(i).itemID+"x"+b.d().h(i).units;System.out.println(o);}break;
   case "where":{var pl=net.fdgames.GameWorld.GameData.a().player;System.out.println("WHERE "+pl.x+","+pl.y+" speed "+pl.speedModifier);break;}
   case "talk":{var party=net.fdgames.GameWorld.GameData.a().party;var ns=net.fdgames.GameLevel.GameLevelData.g();
    var who=p[1].equals("companion")?party.c():(net.fdgames.GameEntities.Final.NPC)ns.get(ns.size()-1);
    var talk=new net.fdgames.TiledMap.g(who.aj(),p[2]);talk.e();net.fdgames.UI.P.a();net.fdgames.UI.P.q().a(talk);System.out.println("TALK "+who.aa()+" party="+party.b());break;}
   case "talking":net.fdgames.UI.P.a();System.out.println("TALKING "+net.fdgames.UI.P.q().isVisible()+" stopped="+net.fdgames.GameLevel.GameLevel.m()+","+net.fdgames.GameLevel.GameLevel.n());break;
   case "near":{var pl=net.fdgames.GameWorld.GameData.a().player;for(var n:net.fdgames.GameLevel.GameLevelData.g())if(n.aa().contains(p[1])){pl.x=n.x+40;pl.y=n.y;System.out.println("NEAR "+n.aa());break;}}break;
   case "loadprof":loadprof();break;
   case "profile":profile(Integer.parseInt(p[1]));break;
   case "dump":dump(net.fdgames.UI.P.a().l().getRoot(),0);break;
   case "shot":shot(p[1]);break;
  }
 }
 /** Samples the main thread while the game loads a save, and prints a call tree with milliseconds. */
 static void loadprof(){
  Thread main=Thread.currentThread();
  Thread t=new Thread(()->{
   TreeMap<String,Double> tree=new TreeMap<>();long end=System.nanoTime()+9_000_000_000L,last=System.nanoTime();
   while(System.nanoTime()<end){
    try{Thread.sleep(2);}catch(InterruptedException e){}
    StackTraceElement[] st=main.getStackTrace();long now=System.nanoTime();double ms=(now-last)/1e6;last=now;
    int k=st.length-1;while(k>=0&&!(st[k].getClassName().endsWith("Serializer")))k--;
    boolean in=k>=0;if(!in)for(var f:st)if(f.getMethodName().equals("render")&&f.getClassName().startsWith("net.fdgames.a.")||f.getClassName().startsWith("net.fdgames.Render"))in=true;
    if(!in)continue;if(k<0)k=st.length-1;
    for(int i=0;i<=k;i++)if(st[i].getClassName().endsWith("AnimationSet")){k=i;break;}
    if(st[k].getClassName().endsWith("AnimationSet")){for(var e:Thread.getAllStackTraces().entrySet())if(e.getKey()!=main&&e.getKey()!=Thread.currentThread()&&e.getKey().getName().contains("ssync")||e.getKey().getName().contains("AssetManager")||e.getKey().getName().contains("sync")){String o="/ASYNC "+e.getKey().getName();var q=e.getValue();for(int i=q.length-1,d=0;i>=0&&d<14;i--,d++){o+="/"+q[i].getClassName()+"."+q[i].getMethodName();tree.merge(o,ms,Double::sum);}}}
    String path="";for(int i=k,d=0;i>=0&&d<40;i--,d++){path+="/"+st[i].getClassName().replaceAll("^(net.fdgames|com.badlogic.gdx|java.util|java.lang)\\.","")+"."+st[i].getMethodName();tree.merge(path,ms,Double::sum);}
   }
   for(var e:tree.entrySet())if(e.getValue()>25){int d=e.getKey().split("/").length;System.out.printf("LP %7.0f ms %s%s%n",e.getValue(),"  ".repeat(d),e.getKey().substring(e.getKey().lastIndexOf('/')+1));}
   System.out.println("LP DONE");
  });t.setDaemon(true);t.setPriority(10);t.start();
 }
 static void profile(int samples){
  Thread main=Thread.currentThread();
  Thread t=new Thread(()->{
   Map<String,Integer> self=new HashMap<>(),all=new HashMap<>();
   for(int i=0;i<samples;i++){
    try{Thread.sleep(7);}catch(InterruptedException e){}
    StackTraceElement[] st=main.getStackTrace();if(st.length==0)continue;
    self.merge(st[0].getClassName()+"."+st[0].getMethodName(),1,Integer::sum);
    Set<String> seen=new HashSet<>();for(var f:st)if(seen.add(f.getClassName()+"."+f.getMethodName()))all.merge(f.getClassName()+"."+f.getMethodName(),1,Integer::sum);
   }
   for(var m:List.of(self,all)){System.out.println(m==self?"PROFILE SELF":"PROFILE INCLUSIVE");
    m.entrySet().stream().sorted((a,b)->b.getValue()-a.getValue()).limit(m==self?40:75).forEach(e->System.out.printf("PROF %5.1f%% %s%n",100.0*e.getValue()/samples,e.getKey()));}
   System.out.println("PROFILE DONE");
  });t.setDaemon(true);t.start();
 }
 static void hit(int hp){hitOn(net.fdgames.GameWorld.GameData.a().player,hp);}
 static void hitOn(net.fdgames.GameEntities.Character p,int hp){try{
  var d=new net.fdgames.GameEntities.Helpers.Damage[1];
  for(var c:net.fdgames.GameEntities.Helpers.Damage.class.getConstructors()){if(c.getParameterCount()==0)d[0]=(net.fdgames.GameEntities.Helpers.Damage)c.newInstance();}
  var ty=net.fdgames.GameEntities.Helpers.Damage.class.getField("type");ty.set(d[0],ty.getType().getEnumConstants()[1]);d[0].hp=hp;p.a(d[0],1,false,0);System.out.println("HIT "+hp+" hp="+p.sheet.s());
 }catch(Exception e){e.printStackTrace(System.out);}}
 static void info(){var p=net.fdgames.GameWorld.GameData.a().player;int items=0;for(var c:net.fdgames.GameLevel.GameLevelData.h())items+=c.gold;
  System.out.println("INFO hp="+p.sheet.s()+" xp="+p.sheet.stats.k()+" gold="+p.Y()+" recover="+p.O()+" loots="+net.fdgames.GameLevel.GameLevelData.e().size()+" npcs="+net.fdgames.GameLevel.GameLevelData.g().size()+" containerGold="+items);}
 static void dump(com.badlogic.gdx.scenes.scene2d.Actor a,int d){
  if(!a.isVisible())return;
  StringBuilder l=new StringBuilder();for(int i=0;i<a.getListeners().b;i++)l.append(' ').append(((Object[])a.getListeners().a)[i].getClass().getName());
  System.out.println("DUMP "+"  ".repeat(d)+a.getClass().getName()+" ^"+a.getClass().getSuperclass().getSimpleName()+" "+a.getTouchable()+" "+(int)a.getWidth()+"x"+(int)a.getHeight()+" @"+(int)a.getX()+","+(int)a.getY()+l+(a instanceof com.badlogic.gdx.scenes.scene2d.ui.Label q?" '"+q.getText()+"' scale="+q.getFontScaleX()+" align="+q.getLabelAlign():""));
  if(a instanceof com.badlogic.gdx.scenes.scene2d.Group g)for(int i=0;i<g.getChildren().b;i++)dump((com.badlogic.gdx.scenes.scene2d.Actor)((Object[])g.getChildren().a)[i],d+1);
 }
 static void shot(String path){
  try{int w=1920,h=1080;w=com.badlogic.gdx.Gdx.graphics.getWidth();h=com.badlogic.gdx.Gdx.graphics.getHeight();int k=GdxGlDispatch.nOutputScale();w*=k;h*=k;ByteBuffer b=ByteBuffer.allocateDirect(w*h*3);
  GdxGlDispatch.nglPixelStorei(0x0D05,1);GdxGlDispatch.nReadPixels(0,0,w,h,0x1907,0x1401,b,0);GdxGlDispatch.nglPixelStorei(0x0D05,4);
  byte[] row=new byte[w*3];try(OutputStream o=new BufferedOutputStream(new FileOutputStream(path))){o.write(("P6\n"+w+" "+h+"\n255\n").getBytes());for(int y=h-1;y>=0;y--){b.position(y*w*3);b.get(row);o.write(row);}}
  System.out.println("SHOT "+path);}catch(Exception e){e.printStackTrace();}
 }
 static void textInput(boolean on){System.out.println("TEXT INPUT "+on);}
 static String takeText(){return text;}
 static void close(){}
}
