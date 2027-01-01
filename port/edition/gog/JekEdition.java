import com.badlogic.gdx.*;
import com.badlogic.gdx.math.*;
import com.badlogic.gdx.scenes.scene2d.Actor;

/** What differs between the libGDX inside the Steam copy (1.9.12) and the one inside the GOG copy (1.9.8). This one is for GOG. */
final class JekEdition {
    static final String NAME="GOG 1.3.1175";
    private JekEdition(){}
    static float x(Vector2 v){return v.a;}
    static float y(Vector2 v){return v.b;}
    static boolean shown(Actor a){for(;a!=null;a=a.getParent())if(!a.isVisible())return false;return true;}
    static void wheel(InputProcessor p,float x,float y){int n=Math.round(y);if(n!=0)p.scrolled(n);}
    static void failed(Object listener,Throwable why){((Net$HttpResponseListener)listener).a();}
    /** This libGDX makes its own controller manager from a fixed list of names, unless there is one already. */
    @SuppressWarnings("unchecked") static void controllers()throws Exception{
        var f=com.badlogic.gdx.controllers.Controllers.class.getDeclaredField("managers");f.setAccessible(true);
        ((com.badlogic.gdx.utils.ObjectMap<Object,Object>)f.get(null)).a(Gdx.app,new JekControllers());
    }
}
abstract class JekInputEdition implements Input {}
