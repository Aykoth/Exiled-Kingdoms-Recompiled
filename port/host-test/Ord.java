import java.util.*;
/** Prints "OK", or "MOVE class before other" when defining other loads class too early. */
public class Ord{public static void main(String[] a)throws Exception{
 var fl=ClassLoader.class.getDeclaredMethod("findLoadedClass",String.class);fl.setAccessible(true);var l=Ord.class.getClassLoader();
 var ch=Class.forName("JekScale").getDeclaredMethod("change",String.class,String.class);ch.setAccessible(true);var hm=Class.forName("JekScale").getDeclaredMethod("home",String.class);hm.setAccessible(true);
 ch.invoke(null,"com.badlogic.gdx.scenes.scene2d.Stage","com.badlogic.gdx.scenes.scene2d.Touchable");
 List<String> todo=new ArrayList<>(List.of(a[0].split(" ")));
 while(!todo.isEmpty()){String c=todo.remove(0);ch.invoke(null,"net.fdgames.UI."+c,"net.fdgames.UI."+hm.invoke(null,c));
  for(String t:todo)if(fl.invoke(l,"net.fdgames.UI."+t)!=null){System.out.println("MOVE "+t+" "+c);return;}}
 System.out.println("OK");}}
