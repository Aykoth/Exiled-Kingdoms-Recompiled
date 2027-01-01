import com.badlogic.gdx.utils.Disposable;
import java.lang.reflect.Field;
import net.fdgames.Render.GameLevelRenderer;

/**
 * For every area the game gives its one renderer a new physics world, new lights and a new map drawer, and forgets the old
 * ones without releasing them: about 5.5 MB an area, which fills the PS5's memory within an hour of play.
 * They are released here in the frame after they were replaced, when nothing can still be using them.
 */
final class JekLevel {
    private static Field now,world,lights,map;
    private static Object oldRenderer,oldWorld,oldLights,oldMap;
    private static boolean failed;
    static void frame(){
        if(failed)return;
        try{
            if(now==null){
                for(Field f:GameLevelRenderer.class.getDeclaredFields()){
                    if(f.getType()==com.badlogic.gdx.physics.box2d.World.class)world=f;
                    else if(f.getType()==b.j.class)lights=f;
                    else if(f.getType()==net.fdgames.TiledMap.a.class)map=f;
                    else if(f.getType()==GameLevelRenderer.class)now=f;
                    else continue;
                    f.setAccessible(true);
                }
            }
            Object v=now.get(null);
            if(v==null){oldRenderer=oldWorld=oldLights=oldMap=null;return;} // the game itself released the lights and the map drawer
            Object w=world.get(v),l=lights.get(v),m=map.get(v);
            if(v==oldRenderer&&w==oldWorld&&l==oldLights&&m==oldMap)return;
            Object pw=oldWorld,pl=oldLights,pm=oldMap;boolean same=v==oldRenderer;
            oldRenderer=v;oldWorld=w;oldLights=l;oldMap=m;
            if(!same)return;
            if(pl!=null&&pl!=l){ // before the world that its lights belong to
                Field f=b.j.class.getDeclaredField("B");f.setAccessible(true);Object shade=f.get(pl);
                ((b.j)pl).dispose();
                if(shade!=null)for(String n:new String[]{"g","i"}){ // the two of its four shaders that dispose() forgets
                    f=shade.getClass().getDeclaredField(n);f.setAccessible(true);
                    if(f.get(shade) instanceof com.badlogic.gdx.graphics.glutils.ShaderProgram p)p.dispose();
                }
            }
            if(pw!=null&&pw!=w)((Disposable)pw).dispose();
            if(pm!=null&&pm!=m)((net.fdgames.TiledMap.a)pm).c().dispose();
        }catch(ReflectiveOperationException|RuntimeException e){failed=true;OriginalGameBootHost.log("old area not released: "+e);}
    }
}
