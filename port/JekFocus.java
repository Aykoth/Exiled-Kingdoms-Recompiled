import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.*;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import java.util.ArrayList;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Controller selection for the game's menus, which were made for a mouse. The D-pad or stick moves a
 * highlight between the clickable widgets of the front window; confirming sends that widget a touch.
 */
final class JekFocus {
    private Stage stage;
    private Group scope,quick;
    private Actor current;
    private int age;
    private boolean chosen,assigning,wasAssigning;
    private final Map<Actor,Actor> remembered=new WeakHashMap<>();
    private final ArrayList<Actor> found=new ArrayList<>();
    private Texture pixel;

    /** The window (or whole menu) that owns the controller, or null while playing. */
    boolean active(){return scope!=null;}
    Stage stage(){return stage;}
    Actor current(){return current;}
    /** The item window itself is in front, with no question or other window over it. */
    boolean items(){return !assigning&&scope!=null&&items(scope);}
    private static boolean items(Group w){return w.getClass().getName().equals("net.fdgames.UI.a.e");} // a class of the same name hides the package

    /** The window that Back closes; null while playing, in a whole-screen menu, in a conversation and in the story's ending. */
    Window front(){
        Group g=assigning?quick:scope;
        return g instanceof Window w&&!(w instanceof net.fdgames.UI.x)&&!w.getClass().getName().equals("net.fdgames.UI.C")?w:null;
    }
    /** The visible button of a window with one of the game's texts, tried in order. */
    static Actor button(Group w,String... names){
        for(String n:names){Actor a=labelled(w,net.fdgames.Helpers.GameString.a(n));if(a!=null)return a;}
        return null;
    }
    private static Actor labelled(Group g,String text){
        Object[] c=g.getChildren().a;int n=g.getChildren().b;
        for(int i=0;i<n;i++){
            Actor a=(Actor)c[i];if(!a.isVisible())continue;
            if(a instanceof TextButton b){if(!b.isDisabled()&&b.getText().toString().replaceAll("\\[[A-Z]*\\]","").trim().equalsIgnoreCase(text))return b;}
            else if(a instanceof Group h){Actor f=labelled(h,text);if(f!=null)return f;}
        }
        return null;
    }

    /** The question "How many units?" of shops, vaults and loot, while it waits for an answer. */
    net.fdgames.UI.aS amount(){return scope instanceof net.fdgames.UI.aS q&&net.fdgames.UI.aS.b?q:null;}
    void update(Stage s,boolean wholeStage){
        Group next=null;
        if(s!=null){
            Object[] a=s.getRoot().getChildren().a;int n=s.getRoot().getChildren().b;
            for(int i=n-1;i>=0;i--)if(a[i] instanceof Window w&&w.isVisible()){next=w;break;}
            if(next==null&&wholeStage)next=s.getRoot();
            // With a quick slot chosen, the game waits for an item from the window behind.
            assigning=next!=null&&next.getClass().getName().equals("net.fdgames.UI.a.U")&&JekHints.slotChosen(next);
            if(assigning){
                quick=next;next=null;
                for(int i=n-1;i>=0;i--)if(a[i] instanceof Window w&&w.isVisible()&&items(w)){next=w;break;}
                if(next==null)assigning=false;
            }
        }
        stage=s;
        if(assigning!=wasAssigning&&next!=null){
            wasAssigning=assigning;
            if(assigning){Actor first=JekHints.firstBackpackSlot();if(first!=null)remembered.put(next,first);}
        }
        if(next!=scope){
            if(scope!=null&&current!=null)remembered.put(scope,current);
            scope=next;current=scope==null?null:remembered.get(scope);age=0;chosen=current!=null;
            if(amount()!=null){JekAmount.open(amount());current=JekAmount.button(amount(),0);chosen=true;} // Cross is OK at once
        }
        if(scope!=null&&(age++%12==0||current!=null&&!shown(current)))validate();
        if(scope instanceof net.fdgames.UI.x)answers(scope);
    }
    /** A conversation lights the answer of its own keyboard choice as well as the one pointed at: light only ours. */
    private void answers(Group g){
        Object[] c=g.getChildren().a;int n=g.getChildren().b;
        for(int i=0;i<n;i++){
            if(c[i] instanceof net.fdgames.UI.E row){if(row==current)row.b();else row.a();}
            else if(c[i] instanceof Group h)answers(h);
        }
    }
    private static boolean shown(Actor a){return a.getStage()!=null&&JekEdition.shown(a);}
    private void validate(){
        collect();
        if(current!=null&&found.contains(current)&&(chosen||age>60))return; // windows settle into place first
        Actor best=null;float bx=0,by=0;
        if(current!=null&&chosen&&shown(current)){ // it can no longer be used: go to the next one in its row, not back to a Reset
            float[] c=box(current);float near=Float.MAX_VALUE;
            for(Actor a:found){float[] r=box(a);float d=Math.abs(r[0]+r[2]-c[0]-c[2])+Math.abs(r[1]+r[3]-c[1]-c[3])+(!sameRow(c,r)?2000:r[0]<c[0]?1000:0);if(d<near){near=d;best=a;}}
            if(best!=null){select(best);return;}
        }
        for(Actor a:found){
            float[] r=box(a);float y=r[3],x=r[0];
            if(best==null||y>by+8||(y>by-8&&x<bx)){best=a;bx=x;by=y;}
        }
        if(best!=current)select(best);
    }
    private void collect(){found.clear();if(scope!=null)visit(scope);if(assigning)visit(quick);} // its Clear and Exit stay in reach
    private boolean visit(Actor a){
        if(!a.isVisible()||a.getTouchable().name().equals("disabled"))return false;
        boolean inside=false;
        if(a instanceof Group g&&!(a instanceof Button)){
            Object[] c=g.getChildren().a;int n=g.getChildren().b;
            for(int i=0;i<n;i++)inside|=visit((Actor)c[i]);
        }
        if(inside)return true;
        if(!a.isTouchable()||(a.getListeners().b==0&&!a.getClass().getName().equals("net.fdgames.UI.a.E"))||a==scope||a==quick||a instanceof Window||a instanceof ScrollPane)return false;
        if(a instanceof Button b&&b.isDisabled())return false;
        // Inventory slots (UI.a.E) have no listener of their own; their window handles the touch.
        if(a.getWidth()<4||a.getHeight()<4||!(reachable(a)||a.firstAscendant(ScrollPane.class)!=null))return false;
        if(assigning&&!a.isDescendantOf(quick)&&!a.getClass().getName().equals("net.fdgames.UI.a.E"))return false;
        found.add(a);return true;
    }
    /** Left, bottom, right, top in stage units. */
    private static float[] box(Actor a){
        Vector2 p=a.localToStageCoordinates(new Vector2(0,0)),q=a.localToStageCoordinates(new Vector2(a.getWidth(),a.getHeight()));
        return new float[]{JekEdition.x(p),JekEdition.y(p),JekEdition.x(q),JekEdition.y(q)};
    }
    private boolean reachable(Actor a){
        float[] r=box(a);Actor hit=stage.hit((r[0]+r[2])/2,(r[1]+r[3])/2,true);
        return hit!=null&&hit.isDescendantOf(a);
    }
    void move(int dx,int dy){
        if(scope==null)return;
        if(dx!=0&&current instanceof Slider s){
            float range=s.getMaxValue()-s.getMinValue();
            s.setValue(s.getValue()+dx*Math.max(s.getStepSize(),range*0.05f));return;
        }
        validate();chosen=true;
        if(current==null)return;
        float[] c=box(current);Actor best=null;float score=Float.MAX_VALUE;
        boolean row=false; // sideways moves stay in the row whenever it holds anything else
        if(dx!=0)for(Actor a:found)row|=a!=current&&sameRow(c,box(a));
        for(Actor a:found){
            if(a==current)continue;
            float[] r=box(a);if(row&&!sameRow(c,r))continue;
            float cx=(r[0]+r[2]-c[0]-c[2])/2,cy=(r[1]+r[3]-c[1]-c[3])/2;
            float along=dx!=0?cx*dx:cy*dy;if(along<3)continue;
            float gap=dx!=0?Math.max(0,Math.max(r[1]-c[3],c[1]-r[3])):Math.max(0,Math.max(r[0]-c[2],c[0]-r[2]));
            float v=along+3*gap+0.3f*Math.abs(dx!=0?cy:cx);
            if(dx!=0&&gap>0&&gap>along)continue;
            if(v<score){score=v;best=a;}
        }
        if(best!=null)select(best);
    }
    private static boolean sameRow(float[] a,float[] b){
        return Math.min(a[3],b[3])-Math.max(a[1],b[1])>0.3f*Math.min(a[3]-a[1],b[3]-b[1]);
    }
    private void select(Actor a){
        current=a;if(a==null)return;
        ScrollPane pane=a.firstAscendant(ScrollPane.class);
        if(pane!=null&&pane.getWidget()!=null){
            Vector2 p=a.localToAscendantCoordinates(pane.getWidget(),new Vector2(0,0));
            pane.scrollTo(JekEdition.x(p),JekEdition.y(p),a.getWidth(),a.getHeight());pane.updateVisualScroll();
        }
        int[] at=center();stage.mouseMoved(at[0],at[1]);
    }
    void scroll(float amount){
        if(scope==null||amount==0)return;
        ScrollPane pane=current==null?null:current.firstAscendant(ScrollPane.class);
        if(pane==null)pane=find(scope);
        if(pane!=null)pane.setScrollY(Math.max(0,Math.min(pane.getMaxY(),pane.getScrollY()+amount)));
    }
    private static ScrollPane find(Group g){
        Object[] c=g.getChildren().a;int n=g.getChildren().b;
        for(int i=0;i<n;i++){
            if(!((Actor)c[i]).isVisible())continue;
            if(c[i] instanceof ScrollPane p)return p;
            if(c[i] instanceof Group h){ScrollPane p=find(h);if(p!=null)return p;}
        }
        return null;
    }
    /** Window coordinates of the selected widget, y down. */
    int[] center(){return center(current);}
    int[] center(Actor of){
        float[] r=box(of);Vector2 p=stage.stageToScreenCoordinates(new Vector2((r[0]+r[2])/2,(r[1]+r[3])/2));
        return new int[]{Math.round(JekEdition.x(p)),Math.round(JekEdition.y(p))};
    }
    void draw(SpriteBatch batch,int height,long nanos){
        if(scope==null||current==null||!shown(current)||!reachable(current))return;
        if(pixel==null){Pixmap m=new Pixmap(1,1,Pixmap$Format.RGBA8888);m.drawPixel(0,0,0xffd24aff);pixel=new Texture(m);m.dispose();}
        float[] r=box(current);
        Vector2 a=stage.stageToScreenCoordinates(new Vector2(r[0],r[1])),b=stage.stageToScreenCoordinates(new Vector2(r[2],r[3]));
        float pulse=2+1.5f*(float)Math.sin(nanos/1.6e8),t=Math.max(3,height/360f);
        float left=JekEdition.x(a),top=JekEdition.y(a),x=left-pulse-t,y=height-top-pulse-t,w=JekEdition.x(b)-left+2*(pulse+t),h=top-JekEdition.y(b)+2*(pulse+t);
        batch.draw(pixel,x,y,w,t);batch.draw(pixel,x,y+h-t,w,t);batch.draw(pixel,x,y,t,h);batch.draw(pixel,x+w-t,y,t,h);
    }
}
