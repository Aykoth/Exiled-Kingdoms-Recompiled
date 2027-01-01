import com.badlogic.gdx.*;
import com.badlogic.gdx.math.*;
import com.badlogic.gdx.scenes.scene2d.Actor;

/** What differs between the libGDX inside the Steam copy (1.9.12) and the one inside the GOG copy (1.9.8). This one is for Steam. */
final class JekEdition {
    static final String NAME="Steam 1.3.1210";
    private JekEdition(){}
    static float x(Vector2 v){return v.b;}
    static float y(Vector2 v){return v.c;}
    static boolean shown(Actor a){return a.ancestorsVisible();}
    static void wheel(InputProcessor p,float x,float y){p.scrolled(x,y);}
    static void failed(Object listener,Throwable why){((Net$HttpResponseListener)listener).failed(why);}
    /** Once Gdx.app is there and before the game asks for a controller. */
    static void controllers(){com.badlogic.gdx.controllers.Controllers.preferredManager="JekControllers";}
}
/** The parts of Input that only this libGDX has. */
abstract class JekInputEdition implements Input {
    public void setOnscreenKeyboardVisible(boolean on,Input$OnscreenKeyboardType t){setOnscreenKeyboardVisible(on);}
    public void getTextInput(Input$TextInputListener l,String a,String b,String c,Input$OnscreenKeyboardType t){getTextInput(l,a,b,c);}
}
