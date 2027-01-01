import com.badlogic.gdx.controllers.*;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;

/** libGDX controller manager backed by JekInput; selected through Controllers.preferredManager. */
public final class JekControllers implements ControllerManager {
    private final Array<Controller> controllers=new Array<>();
    private final Array<ControllerListener> listeners=new Array<>();
    public JekControllers(){controllers.a(new Pad());}
    @Override public Array<Controller> getControllers(){return controllers;}
    @Override public void addListener(ControllerListener l){listeners.a(l);}
    @Override public void removeListener(ControllerListener l){}
    @Override public Array<ControllerListener> getListeners(){return listeners;}
    @Override public void clearListeners(){}

    /** Uses the button and axis numbers of the game's own default controller bindings. */
    private static final class Pad implements Controller {
        @Override public boolean getButton(int id){return JekInput.instance!=null&&JekInput.instance.padButton(id);}
        @Override public float getAxis(int id){return JekInput.instance==null?0:JekInput.instance.padAxis(id);}
        @Override public PovDirection getPov(int id){return PovDirection.center;}
        @Override public boolean getSliderX(int id){return false;}
        @Override public boolean getSliderY(int id){return false;}
        @Override public Vector3 getAccelerometer(int id){return new Vector3();}
        @Override public void setAccelerometerSensitivity(float s){}
        @Override public String getName(){return "PS5 controller";}
        @Override public void addListener(ControllerListener l){}
        @Override public void removeListener(ControllerListener l){}
    }
}
