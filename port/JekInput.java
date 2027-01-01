import com.badlogic.gdx.*;
import com.badlogic.gdx.scenes.scene2d.Stage;
import java.util.*;

/**
 * Controller-only input. JekFocus turns menu selection into touches; gameplay reads the pad through
 * JekControllers. There is no pointer, except in the PC version: there, mouse and keyboard go to the game as they are
 * for as long as they are the last thing used.
 */
final class JekInput implements Input {
    static JekInput instance;
    private static final int KEY_C=31,KEY_M=41,INTERACT=61,ESCAPE=131,END=132,UP=19,DOWN=20,LEFT=21,RIGHT=22;
    private final int width,height;
    private final boolean[] keys=new boolean[256],just=new boolean[256];
    private final Set<Integer> catchKeys=new HashSet<>();
    private InputProcessor processor;
    private int lastX,lastY,buttons,heldX,heldY;
    private float repeat;
    final JekFocus focus=new JekFocus();
    private InputProcessor pressed;
    private final float[] axes=new float[6];
    private boolean touched,justTouched,keyboard,map,swallow;
    private long eventTime;

    JekInput(int width,int height){this.width=width;this.height=height;lastX=width/2;lastY=height/2;instance=this;if(JekDesk.PC){JekPad.nPc();mouse=true;}}
    /** PC version: mouse and keyboard were used last, not the controller. */
    static boolean mouse;
    private final int[] events=new int[1024];
    private int mouseButtons;
    private static int cursor=-1;
    static void cursor(int id){if(id==cursor)return;cursor=id;if(JekDesk.PC)JekPad.nPoint(id,mouse);}
    /** All let go, when the player changes to the other kind of control or to another window. */
    private void release(){
        for(int k=0;k<256;k++)if(keys[k])key(k,false);
        if(touched){touched=false;var p=pressed!=null?pressed:processor;pressed=null;if(p!=null)p.touchUp(lastX,lastY,0,0);}
        mouseButtons=0;
    }
    /** Mouse and keyboard, in the order in which they came. True while they are in use. */
    private boolean pc(boolean gameplay,float dt){
        int n=JekPad.nEvents(events);boolean before=mouse;
        int[] s=JekPad.state;
        if((s[1]&~0)!=0||Math.abs(axis(s[2]))+Math.abs(axis(s[3]))+Math.abs(axis(s[4]))+Math.abs(axis(s[5]))>0.5f)mouse=false;
        else for(int i=0;i<n;i++)if(events[i*4]==1||events[i*4]==4||events[i*4]==6||events[i*4]==7){mouse=true;break;}
        if(mouse!=before){release();JekPad.nPoint(cursor,mouse);lastX=width/2;lastY=height/2;OriginalGameBootHost.log(mouse?"mouse and keyboard":"controller");}
        if(!mouse)return false;
        buttons=0;Arrays.fill(axes,0);
        for(int i=0;i<n;i++){
            int a=events[i*4+1],b=events[i*4+2],c=events[i*4+3];
            switch(events[i*4]){
                case 1->{
                    if(a==ESCAPE&&JekMenu.shown()){JekMenu.hide();break;}
                    if(a>0&&a<256&&!keys[a]){keys[a]=just[a]=true;if(processor!=null)processor.keyDown(a);}}
                case 2->{if(a>0&&a<256&&keys[a]){keys[a]=false;if(processor!=null)processor.keyUp(a);}} // "just" stays for this frame: a quick tap counts
                case 3->{if(processor!=null)processor.keyTyped((char)a);}
                case 4->{place(a,b);mouseButtons|=1<<c;if(c==0)touched=justTouched=true;if(processor!=null)processor.touchDown(lastX,lastY,0,c);}
                case 5->{place(a,b);mouseButtons&=~(1<<c);if(c==0)touched=false;if(processor!=null)processor.touchUp(lastX,lastY,0,c);}
                case 6->{place(a,b);if(processor!=null){if(mouseButtons!=0)processor.touchDragged(lastX,lastY,0);else processor.mouseMoved(lastX,lastY);}}
                case 7->{if(processor!=null)processor.scrolled(-b,-a);}
                case 8->release();
                default->{}
            }
        }
        focus.update(null,false);
        if(gameplay){JekPadFont.names();JekHints.frame(gameStage());}
        JekHints.quick(false,gameplay&&keys[QUICKLOAD],true,dt);
        return true;
    }
    private static final int QUICKLOAD=251; // F8, beside the game's own F9 for quick save
    /** From the window's points to the picture's, which has half the size on a 4K screen. */
    private void place(int x,int y){int k=JekDisplay.scale();lastX=x/k;lastY=y/k;}
    boolean quitRequested(){return (JekPad.state[0]&JekPad.QUIT)!=0;}
    private boolean pad(int bit){return (buttons&(1<<bit))!=0;}
    private static float axis(int raw){float v=Math.max(-1f,raw/32767f);return Math.abs(v)<0.18f?0:v;}

    boolean padButton(int id){
        if(shift())return false; // L2 held: the same buttons are the second set
        switch(id){
            case 96:return pad(JekPad.CROSS)&&!focus.active()&&!swallow;
            case 97:return pad(JekPad.CIRCLE)&&!backUsed;
            case 99:return pad(JekPad.SQUARE)&&!focus.active();
            case 100:return pad(JekPad.TRIANGLE)&&gold!=1; // the press that took gold and closed the window is no skill
            case 102:return pad(JekPad.L1);
            case 103:return pad(JekPad.R1);
            default:return false;
        }
    }
    float padAxis(int id){
        switch(id){
            case 0:return focus.active()?0:axes[0]; // an open window takes the stick for selection
            case 1:return focus.active()?0:axes[1];
            default:return 0;
        }
    }

    void frame(float dt,boolean gameplay){
        Arrays.fill(just,false);justTouched=false;eventTime=System.nanoTime();
        JekPad.poll();
        int[] s=JekPad.state;
        if(JekDesk.PC){
            Stage shown=gameplay?gameStage():processor instanceof Stage t?t:null;JekMenu.extend(shown,gameplay);
            if(pc(gameplay,dt))return;
            s[0]&=~(JekPad.TEXT_DONE|JekPad.KEYBOARD);
        }
        if((s[0]&JekPad.TEXT_DONE)!=0)deliverText();
        keyboard=(s[0]&JekPad.KEYBOARD)!=0;
        buttons=keyboard?0:s[1];
        for(int i=0;i<4;i++)axes[i]=keyboard?0:axis(s[2+i]);
        map=gameplay&&mapMode();
        Stage stage=gameplay?gameStage():processor instanceof Stage t?t:null;
        JekMenu.extend(stage,gameplay);
        boolean back=pad(JekPad.CIRCLE)||pad(JekPad.OPTIONS);
        if(!back)backUsed=false;
        else if(!backHeld&&JekMenu.shown()){JekMenu.hide();backUsed=true;} // closes only our window
        focus.update(stage,!gameplay||map);
        var amount=focus.amount();
        if(back&&!backHeld&&amount!=null&&!touched){ // Circle is Cancel, and closes nothing else
            backUsed=true;press(stage,JekAmount.button(amount,1));
        }
        if(gameplay&&!backUsed&&!backHeld&&!touched&&pad(JekPad.CIRCLE)&&endTalk())backUsed=true;
        // Circle goes back: it presses the front window's own button for that.
        openers(gameplay);
        var front=focus.front();
        if(!backUsed&&!backHeld&&!touched&&pad(JekPad.CIRCLE)&&front!=null){
            var button=JekFocus.button(front,"BACK_TO_GAME","BACK","CANCEL","NO","EXIT","OK");
            if(button!=null){
                int menu=opener.getOrDefault(front,0);
                backUsed=true;press(stage,button);
                if(gameplay&&menu!=0){reopen=menu;reopenIn=4;}
            }
        }
        if(!pad(JekPad.TRIANGLE))gold=0;
        else if(gold==0){ // in a loot window, only the gold
            var take=gameplay&&!touched&&focus.items()?JekHints.goldButton():null;
            gold=take!=null&&take.ancestorsVisible()?1:2;
            if(gold==1)press(stage,take);
        }
        backHeld=back;
        boolean cross=pad(JekPad.CROSS);
        if(!cross)swallow=false;else if(focus.active())swallow=true; // the closing press must not attack

        int dx=pad(JekPad.LEFT)?-1:pad(JekPad.RIGHT)?1:0,dy=pad(JekPad.UP)?1:pad(JekPad.DOWN)?-1:0;
        if(dx==0&&dy==0&&!map){ // on the map the sticks pan instead
            if(Math.abs(axes[0])>0.5f&&Math.abs(axes[0])>=Math.abs(axes[1]))dx=axes[0]<0?-1:1;
            else if(Math.abs(axes[1])>0.5f)dy=axes[1]<0?1:-1;
        }
        if(focus.active()&&!touched){
            boolean first=dx!=heldX||dy!=heldY;
            if(first)repeat=0.35f;else repeat-=dt;
            if((dx!=0||dy!=0)&&(first||repeat<=0)){
                if(!first)repeat=0.12f;
                if(amount!=null)JekAmount.change(amount,dx+10*dy);else focus.move(dx,dy);
            }
            if(!map)focus.scroll(axes[3]*height*dt);
        }
        heldX=dx;heldY=dy;

        if(!touched&&cross&&!crossHeld){
            InputProcessor target=null;
            if(focus.active()&&focus.current()!=null){int[] at=focus.center();lastX=at[0];lastY=at[1];target=focus.stage();}
            else if(!gameplay){lastX=width/2;lastY=height/2;target=processor;}
            if(target!=null){pressed=target;touched=justTouched=true;target.touchDown(lastX,lastY,0,0);}
        }else if(touched&&!cross){
            touched=false;pressed.touchUp(lastX,lastY,0,0);pressed=null;
            lastX=width/2;lastY=height/2;
        }
        crossHeld=cross;
        key(LEFT,map&&axes[0]+axes[2]<-0.3f);key(RIGHT,map&&axes[0]+axes[2]>0.3f);
        key(UP,map&&axes[1]+axes[3]<-0.3f);key(DOWN,map&&axes[1]+axes[3]>0.3f);
        int again=0; // the menu that a window came from, unless it is still there
        if(reopen!=0&&--reopenIn<=0){if(gameplay&&!focus.active()&&!map)again=reopen;reopen=0;}
        key(ESCAPE,again==ESCAPE||!backUsed&&(pad(JekPad.OPTIONS)||(!gameplay&&pad(JekPad.CIRCLE))));
        // The D-pad uses the quick items. L2 tapped is the character window; held, it gives the second set of actions.
        // A button already down when a window closes does nothing until it is released.
        boolean second=gameplay&&shift(),any=false;
        if(focus.active())stale=buttons;else stale&=buttons;
        for(int[] p:FIRST)key(p[1],gameplay&&!focus.active()&&!shift()&&pad(p[0])&&(stale>>p[0]&1)==0);
        for(int[] p:SECOND){boolean on=second&&pad(p[0])&&(stale>>p[0]&1)==0;any|=on;key(p[1],on);}
        boolean chart=second&&pad(JekPad.UP)&&(stale>>JekPad.UP&1)==0;any|=chart; // the map without a touchpad, for streaming to a PlayStation Portal
        boolean tap=false;
        if(gameplay)JekPadFont.names();
        if(pad(JekPad.L2)){if(!shiftHeld){shiftUsed=false;shiftTime=0;}shiftTime+=dt;shiftUsed|=any;}
        else tap=shiftHeld&&!shiftUsed&&shiftTime<0.4f;
        shiftHeld=pad(JekPad.L2);
        key(KEY_C,again==KEY_C||gameplay&&tap);
        key(KEY_M,gameplay&&pad(JekPad.TOUCHPAD)||chart);
        // R2 interacts, and in the loot window it is Take All; the press that opened the window does not count.
        boolean loot=gameplay&&looting();
        // With an item chosen, R2 is the button below it. One press does one of these, whatever the window becomes.
        boolean items=gameplay&&focus.items();
        if(!pad(JekPad.R2))use=0;
        else if(use==0)use=!focus.active()?1:loot?2:items&&JekHints.usable(true)?3:4;
        // Of several people or things in reach, the right stick chooses.
        boolean near=gameplay&&!focus.active()&&!map;JekPick.frame(near,near?axes[2]:0);
        boolean picked=near&&use==1&&(chose||!useHeld&&JekPick.take());chose=picked;useHeld=pad(JekPad.R2);
        key(INTERACT,gameplay&&!picked&&(use==1&&!focus.active()||use==2&&loot));
        key(TAKE,use==3&&items);
        if(!pad(JekPad.SQUARE))other=0;
        else if(other==0)other=items&&JekHints.usable(false)?1:2;
        key(DROP,other==1&&items);
        if(gameplay)JekHints.frame(stage);
        key(JekHints.QUICKSAVE,JekHints.quick(gameplay&&pad(JekPad.L3),gameplay&&pad(JekPad.R3),!focus.active()&&!map,dt));
    }
    private static final int[][] SECOND={{JekPad.SQUARE,12},{JekPad.TRIANGLE,13},{JekPad.L1,14},{JekPad.R1,15},
        {JekPad.CROSS,46},{JekPad.LEFT,42},{JekPad.RIGHT,40},{JekPad.DOWN,248}}; // recovery, companion, journal, item 5
    private static final int[][] FIRST={{JekPad.LEFT,244},{JekPad.UP,245},{JekPad.RIGHT,246},{JekPad.DOWN,247}};
    private boolean chose,useHeld;
    private int stale;
    private boolean shiftHeld,shiftUsed;private float shiftTime;
    private boolean shift(){return pad(JekPad.L2)&&!focus.active();}
    private void press(Stage stage,com.badlogic.gdx.scenes.scene2d.Actor a){
        int[] at=focus.center(a);touched=justTouched=true;lastX=at[0];lastY=at[1];
        stage.touchDown(at[0],at[1],0,0);touched=false;stage.touchUp(at[0],at[1],0,0);lastX=width/2;lastY=height/2;
    }
    /** Remembers which windows were opened from the pause menu or the character window. */
    private void openers(boolean gameplay){
        var now=gameplay?focus.front():null;
        if(now==null){if(++noWindow>4)before=null;return;}
        noWindow=0;if(now==before)return;
        int from=before instanceof net.fdgames.UI.am?ESCAPE:before!=null&&JekFocus.button(before,"JOURNAL")!=null?KEY_C:0;
        if(before==null||from!=0&&opener.getOrDefault(before,0)==0)opener.put(now,now instanceof net.fdgames.UI.am?0:from);
        before=now;
    }
    private final java.util.WeakHashMap<Object,Integer> opener=new java.util.WeakHashMap<>();
    private com.badlogic.gdx.scenes.scene2d.ui.Window before;private int noWindow,reopen,reopenIn;
    private boolean crossHeld,backHeld,backUsed;private int use,other,gold;
    private static final int TAKE=44,DROP=43; // the game's own keys for the two item buttons
    private static java.lang.reflect.Field speaker;
    /** Circle ends a conversation with the companion, like an answer that says goodbye. Others can matter to a quest: there the player answers. */
    private static boolean endTalk(){
        try{
            var party=net.fdgames.GameWorld.GameData.a().party;var talk=net.fdgames.UI.P.q();
            if(talk==null||!talk.isVisible()||!party.b())return false;
            if(speaker==null){speaker=talk.getClass().getDeclaredField("t");speaker.setAccessible(true);}
            var who=(net.fdgames.TiledMap.Objects.MapConversation)speaker.get(talk);
            if(who==null||who.a()!=party.c().aj())return false;
            talk.e();return true;
        }catch(ReflectiveOperationException|RuntimeException notReady){return false;}
    }
    private static Stage gameStage(){
        try{return net.fdgames.UI.P.a().l();}catch(RuntimeException notReady){return null;}
    }
    private static boolean looting(){
        try{return net.fdgames.UI.P.a().g.d();}catch(RuntimeException notReady){return false;}
    }
    private static boolean mapMode(){
        try{return net.fdgames.UI.P.a().d()!=0;}catch(RuntimeException notReady){return false;}
    }
    private void key(int code,boolean down){
        if(keys[code]==down)return;
        keys[code]=down;just[code]=down;
        if(processor!=null){if(down)processor.keyDown(code);else processor.keyUp(code);}
    }
    /** Replaces the focused field with the text confirmed in the system keyboard. */
    private void deliverText(){
        String text=JekPad.takeText();JekPad.textInput(false);
        if(text.isEmpty()||processor==null)return;
        processor.keyDown(END);processor.keyUp(END);
        for(int i=0;i<64;i++)processor.keyTyped('\b');
        for(int i=0;i<text.length();i++)if(text.charAt(i)>=' ')processor.keyTyped(text.charAt(i));
    }

    public int getX(){return lastX;}
    public int getX(int p){return p==0?getX():0;}
    public int getY(){return lastY;}
    public int getY(int p){return p==0?getY():0;}
    public int getDeltaX(){return 0;}
    public int getDeltaX(int p){return 0;}
    public int getDeltaY(){return 0;}
    public int getDeltaY(int p){return 0;}
    public int getMaxPointers(){return 1;}
    public boolean isTouched(){return touched;}
    public boolean isTouched(int p){return p==0&&touched;}
    public boolean justTouched(){return justTouched;}
    public float getPressure(){return touched?1:0;}
    public float getPressure(int p){return p==0?getPressure():0;}
    public boolean isButtonPressed(int b){return mouse&&(mouseButtons>>b&1)!=0;} // polled only for walking with the mouse
    public boolean isButtonJustPressed(int b){return b==0&&justTouched;}
    public boolean isKeyPressed(int k){
        if(k==-1){for(boolean b:keys)if(b)return true;return false;}
        return k>=0&&k<256&&(keys[k]||padButton(k));
    }
    public boolean isKeyJustPressed(int k){
        if(k==-1){for(boolean b:just)if(b)return true;return false;}
        return k>=0&&k<256&&just[k];
    }
    public void setInputProcessor(InputProcessor p){processor=p;}
    public InputProcessor getInputProcessor(){return processor;}
    public void setOnscreenKeyboardVisible(boolean on){if(on&&!keyboard&&!JekDesk.PC)JekPad.textInput(true);}
    public void setOnscreenKeyboardVisible(boolean on,Input$OnscreenKeyboardType t){setOnscreenKeyboardVisible(on);}
    public void getTextInput(Input$TextInputListener l,String a,String b,String c){throw new UnsupportedOperationException("text dialog");}
    public void getTextInput(Input$TextInputListener l,String a,String b,String c,Input$OnscreenKeyboardType t){getTextInput(l,a,b,c);}
    public void setCatchBackKey(boolean on){setCatchKey(4,on);}
    public boolean isCatchBackKey(){return isCatchKey(4);}
    public void setCatchMenuKey(boolean on){setCatchKey(82,on);}
    public boolean isCatchMenuKey(){return isCatchKey(82);}
    public void setCatchKey(int k,boolean on){if(on)catchKeys.add(k);else catchKeys.remove(k);}
    public boolean isCatchKey(int k){return catchKeys.contains(k);}
    public long getCurrentEventTime(){return eventTime;}
    public boolean isPeripheralAvailable(Input$Peripheral p){return false;}
    public int getRotation(){return 0;}
    public Input$Orientation getNativeOrientation(){for(Input$Orientation o:Input$Orientation.class.getEnumConstants())if(o.name().equals("Landscape"))return o;return null;}
    public void setCursorCatched(boolean on){}
    public boolean isCursorCatched(){return false;}
    public void setCursorPosition(int nx,int ny){}
    public void vibrate(int ms){}
    public void vibrate(long[] p,int r){}
    public void cancelVibrate(){}
    public float getAccelerometerX(){return 0;}
    public float getAccelerometerY(){return 0;}
    public float getAccelerometerZ(){return 0;}
    public float getGyroscopeX(){return 0;}
    public float getGyroscopeY(){return 0;}
    public float getGyroscopeZ(){return 0;}
    public float getAzimuth(){return 0;}
    public float getPitch(){return 0;}
    public float getRoll(){return 0;}
    public void getRotationMatrix(float[] m){}
}
