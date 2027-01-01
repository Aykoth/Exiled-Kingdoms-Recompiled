import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.Actor;
import net.fdgames.GameEntities.Helpers.Activable;
import net.fdgames.GameWorld.GameData;

/**
 * Several people or things in reach. The game shows a picture for each, up to four, but its key always takes the first one;
 * the others could only be touched. The right stick chooses here, and R2 takes the chosen one.
 */
final class JekPick {
    private static Object[] icons;private static String chosen;private static int index;private static boolean held;private static Texture pixel;
    private JekPick(){}
    static void use(Object list){icons=(Object[])list;}
    private static int count(){
        var p=GameData.a().player;int n=0;
        if(icons==null||p==null||p.activables==null)return 0;
        while(n<p.numActivables&&n<p.activables.length&&n<icons.length&&p.activables[n]!=null)n++;
        return n;
    }
    /** The game makes the list anew all the time, and the order changes as people come and go. */
    private static String key(Activable a){
        var talk=a.d();if(talk!=null)return "talk "+talk.a()+" "+talk.d()+" "+talk.c();
        for(Object o:new Object[]{a.e(),a.f(),a.g(),a.i(),a.j(),a.k()})if(o!=null)return a.c()+" "+System.identityHashCode(o);
        return a.c()+" "+a.b()+" "+a.h();
    }
    static void frame(boolean free,float stick){
        int n=count();index=0;
        if(n==0){if(free)chosen=null;held=Math.abs(stick)>0.3f;return;}
        var list=GameData.a().player.activables;
        for(int i=0;i<n;i++)if(key(list[i]).equals(chosen))index=i;
        if(free&&n>1&&!held&&Math.abs(stick)>0.6f){index=Math.max(0,Math.min(n-1,index+(stick<0?1:-1)));chosen=key(list[index]);} // the first is the rightmost
        if(Math.abs(stick)>0.6f)held=true;else if(Math.abs(stick)<0.3f)held=false;
    }
    /** True when it did what the key would do for the first one. */
    static boolean take(){
        if(index<1||index>=count())return false;
        net.fdgames.UI.P.a().b(index);return true;
    }
    static boolean several(){return !JekInput.mouse&&count()>1;}
    static void draw(Batch b,JekPadFont f){
        int n=count();if(n<2||JekInput.mouse)return;
        var a=(Actor)icons[index];if(!a.isVisible()||!JekEdition.shown(a))return;
        if(pixel==null){Pixmap m=new Pixmap(1,1,Pixmap$Format.RGBA8888);m.drawPixel(0,0,0xffd24aff);pixel=new Texture(m);m.dispose();}
        var at=a.localToStageCoordinates(new Vector2(0,0));float x=JekEdition.x(at)-3,y=JekEdition.y(at)-3,w=a.getWidth()+6,h=a.getHeight()+6;
        b.draw(pixel,x,y,w,3);b.draw(pixel,x,y+h-3,w,3);b.draw(pixel,x,y,3,h);b.draw(pixel,x+w-3,y,3,h);
        var talk=GameData.a().player.activables[index].d();String name=talk==null||talk.c()==null?"":talk.c().replaceAll("\\[[^\\]]*\\]","").trim();
        float right=JekEdition.x(((Actor)icons[0]).localToStageCoordinates(new Vector2(((Actor)icons[0]).getWidth(),0)));
        f.pick(b,name,x+3+a.getWidth()/2,right,y);
    }
}
