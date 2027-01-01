import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.scenes.scene2d.*;
import net.fdgames.UI.P;

/** Names the controller button below the portraits, the recovery and the map button, the skills and the quick items. */
final class JekHud extends Actor {
    private static final String[] CLASSES={"net.fdgames.UI.S","net.fdgames.UI.T","net.fdgames.UI.ah","net.fdgames.UI.ae"}; // what a touch on each one does
    private static final Actor[] found=new Actor[4],slots=new Actor[13]; // slots: 8 skills, 5 quick items
    private static Stage stage;private static int age;
    private JekHud(){setTouchable(Touchable.disabled);}

    static void frame(Stage s){
        if(s==null)return;
        if(s!=stage){stage=s;age=0;s.getRoot().addActorAt(0,new JekHud());}
        if(age++%30==0){java.util.Arrays.fill(found,null);search(s.getRoot());slots();}
        var recover=found[2];
        if(recover!=null&&found[3]!=null&&recover.getParent()==s.getRoot()&&recover.getY()<ROOM)recover.setPosition(recover.getX(),ROOM);
        // The game leaves the quick slots right of the middle: five of 48, one every 68, in a group of their own.
        var bar=slots[8]==null?null:slots[8].getParent();
        if(bar!=null&&bar!=s.getRoot())bar.setPosition(Math.round((s.getWidth()-BAR)/2),LABEL+4);
        // Skills stand in two columns without a gap; make room for a name below each, and between the longer names on the left and the others.
        // The game needs a width of 1200 for its places; on a smaller screen the skills would lie beyond the right edge.
        if(slots[0]!=null&&slots[0].getStage()==s){
            float right=JekEdition.x(slots[0].localToStageCoordinates(new com.badlogic.gdx.math.Vector2(slots[0].getWidth(),0)));
            if(right>s.getWidth()-8)for(int j=0;j<4;j++)if(slots[j]!=null)slots[j].setX(slots[j].getX()-(right+20-s.getWidth()));
        }
        for(int j=0;j<8;j++)if(slots[j]!=null&&slots[j].getParent()!=null){slots[j].setY(LABEL+(j%4)*(slots[j].getHeight()+LABEL));if(j>3)slots[j].setX(slots[0].getX()-90);}
    }
    /** The game keeps them in the order of its keys, 1 to 8 and F1 to F5. */
    private static void slots(){
        try{
            var ui=net.fdgames.UI.P.a();
            for(int g=0;g<2;g++){
                var f=ui.getClass().getDeclaredField(g==0?"ae":"ag");f.setAccessible(true);Object list=f.get(ui);
                for(int j=0,n=Math.min(g==0?8:5,java.lang.reflect.Array.getLength(list));j<n;j++)slots[g*8+j]=(Actor)java.lang.reflect.Array.get(list,j);
            }
        }catch(ReflectiveOperationException|RuntimeException e){OriginalGameBootHost.log("slots "+e);}
    }
    private static final float LABEL=30;
    private static final float BAR=4*68+48;
    private static final float ROOM=172; // the recovery button stands this high, so that its name fits above the map button
    private static void search(Group g){
        Object[] c=g.getChildren().a;int n=g.getChildren().b;
        for(int i=0;i<n;i++){
            if(c[i] instanceof com.badlogic.gdx.scenes.scene2d.ui.Window)continue;
            var a=(Actor)c[i];Object[] l=a.getListeners().a;int m=a.getListeners().b;
            for(int k=0;k<m;k++)for(int j=0;j<4;j++)if(l[k].getClass().getName().equals(CLASSES[j]))found[j]=a;
            if(a instanceof Group h)search(h);
        }
    }
    private static boolean windowOpen(){
        Object[] a=stage.getRoot().getChildren().a;
        for(int i=stage.getRoot().getChildren().b-1;i>=0;i--)if(a[i] instanceof com.badlogic.gdx.scenes.scene2d.ui.Window w&&w.isVisible())return true;
        return false;
    }
    @Override public void draw(Batch b,float alpha){
        if(JekInput.mouse?windowOpen():JekInput.instance.focus.active())return;
        if(!(net.fdgames.assets.GameAssets.ab instanceof JekPadFont f))return;
        JekPick.draw(b,f);
        for(int j=0;j<4;j++){
            var a=found[j];if(a==null||a.getStage()!=stage||!JekEdition.shown(a))continue;
            var at=a.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(0,0));
            f.under(b,j,JekEdition.x(at),JekEdition.y(at)-(j==0?15:j==1?15:3)); // the portraits have a bar of their own below
        }
        for(int j=0;j<13;j++){
            var a=slots[j];if(a==null||a.getStage()!=stage||!a.isVisible()||!JekEdition.shown(a))continue;
            var at=a.localToStageCoordinates(new com.badlogic.gdx.math.Vector2(a.getWidth()/2,0));f.slot(b,j,JekEdition.x(at),JekEdition.y(at));
        }
    }
}
