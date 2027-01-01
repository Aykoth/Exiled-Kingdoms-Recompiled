import com.badlogic.gdx.*;

/** What the interface classes use in place of Gdx; see JekScale. All else is inherited. */
public class JekGdx extends Gdx {
    public static Graphics graphics;
    public static Input input;
    static void init(){
        final Graphics g=Gdx.graphics;final Input real=Gdx.input;
        graphics=OriginalGameBootHost.proxy(Graphics.class,(p,m,a)->switch(m.getName()){
            case "getWidth","getBackBufferWidth"->JekScale.seen(g.getWidth());
            case "getHeight","getBackBufferHeight"->JekScale.seen(g.getHeight());
            default->m.invoke(g,a);
        });
        input=OriginalGameBootHost.proxy(Input.class,(p,m,a)->switch(m.getName()){
            case "getX","getY"->JekScale.seen((Integer)m.invoke(real,a));
            default->m.invoke(real,a);
        });
    }
}
