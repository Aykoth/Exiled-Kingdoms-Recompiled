import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.scenes.scene2d.*;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.*;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.fdgames.assets.Assets;

/** The Cheats and Trophies windows, and the buttons that open them from the title and pause menus. */
final class JekMenu extends Window {
    private static final String LABEL="menuLabelStrongStyle";
    private static final Map<Actor,Boolean> extended=new WeakHashMap<>();
    private static JekMenu open;
    private static Table toast;
    private static long toastStart;

    private JekMenu(float width,float height){
        super("",Assets.b());
        setBackground(Assets.b().getDrawable("windowbg"));
        setMovable(false);setModal(true);setSize(width,height);
    }
    static boolean shown(){return open!=null&&open.getStage()!=null&&open.isVisible();}
    static boolean toasting(){return toast!=null;}
    static void hide(){if(open!=null){open.remove();open=null;}}
    private void show(Stage s){
        hide();setPosition((s.getWidth()-getWidth())/2,(s.getHeight()-getHeight())/2);
        s.addActor(this);open=this;
    }
    private static void clicked(Actor a,Runnable r){
        a.addListener(new ClickListener(){@Override public void clicked(InputEvent e,float x,float y){r.run();}});
    }
    private static TextButton button(String text,String style,Consumer<TextButton> action){
        TextButton b=new net.fdgames.UI.H(text,Assets.b(),style);clicked(b,()->action.accept(b));return b;
    }
    private static Label label(String text,Color c,float scale){
        Label l=new Label(text,Assets.b(),LABEL);l.setFontScale(scale);if(c!=null)l.setColor(c);return l;
    }

    /** Adds the two buttons once to each title or pause menu the game builds. */
    static void extend(Stage stage,boolean gameplay){
        if(stage==null)return;
        Object[] top=stage.getRoot().getChildren().a;int n=stage.getRoot().getChildren().b;
        for(int i=0;i<n;i++){
            Actor a=(Actor)top[i];
            if(gameplay&&a instanceof net.fdgames.UI.am pause&&extended.put(a,true)==null){
                Table row=new Table();
                row.add(button("Cheats","menuButton",b->cheats(stage))).width(150).height(44).space(8);
                row.add(button("Trophies","menuButton",b->trophies(stage))).width(150).height(44).space(8);
                pause.row();pause.add(row).padTop(6);
                pause.setHeight(pause.getHeight()+60);pause.setY(pause.getY()-30);pause.invalidateHierarchy();
            }else if(!gameplay&&a instanceof Table menu&&!(a instanceof Window)&&!extended.containsKey(a)){
                int buttons=0;Table links=null;
                Object[] c=menu.getChildren().a;int m=menu.getChildren().b;
                for(int k=0;k<m;k++){if(c[k] instanceof TextButton)buttons++;else if(c[k].getClass()==Table.class)links=(Table)c[k];}
                if(buttons<5||links==null)continue;
                extended.put(a,true);
                // The forum, wiki and news icons only open a web browser, which this platform does not offer.
                links.clearChildren();
                // Two to a row, so that the menu is no taller than on the smallest screen it has to fit.
                Table pair=new Table();
                pair.add(button("Cheats","mainMenuButton",b->cheats(stage))).width(115).height(49.5f);
                pair.add(button("Trophies","mainMenuButton",b->trophies(stage))).width(115).height(49.5f).padLeft(10);
                links.add(pair);links.row();
                links.add(button("Display","mainMenuButton",b->display(stage))).width(240).height(49.5f).padTop(13.75f);
                links.row();
                // Only with the player's own copy of the mod in place; Setup cannot make that file yet.
                if(JekModes.sorrow||JekModes.installed())links.add(button(JekModes.sorrow?"Exiled Kingdoms":"Sorrow Mod","mainMenuButton",b->sorrow(stage))).width(240).height(49.5f).padTop(13.75f);
                menu.getCell(links).padTop(0).spaceTop(13.75f);menu.invalidateHierarchy();
                if(JekModes.problem){JekModes.problem=false;tell(stage,"Sorrow stopped because of an error, so this is the normal game again.\n\nIf it happens each time, make the Sorrow file again with Setup.");}
            }
        }
    }
    /** Counts down the pictures that still show "Loading" before the other game starts. */
    static int leaving;
    private static void sorrow(Stage stage){
        if(leaving>0)return;
        if(JekModes.sorrow||JekModes.installed()){
            JekMenu w=new JekMenu(620,170);w.add(label("Loading "+(JekModes.sorrow?"Exiled Kingdoms":"Sorrow Mod")+"...",null,1.3f));w.show(stage);leaving=3;return;
        }
        tell(stage,"Sorrow is a large fan-made mod with new quests, lands and companions. It is not included here.\n\nTo add it, download the mod's Android app and choose it in Setup on your PC. Setup then sends it here.");
    }
    private static void tell(Stage stage,String text){
        JekMenu w=new JekMenu(760,430);
        w.add(label("Sorrow Mod",null,1.2f)).padBottom(14);w.row();
        Label l=label(text,null,1f);
        l.setWrap(true);w.add(l).width(660);w.row();
        w.add(button("Back","menuButton",b->hide())).width(220).height(48).padTop(18);w.show(stage);
    }
    private static void cheats(Stage stage){
        JekMenu w=new JekMenu(560,716);
        w.add(label("Cheats",null,1.2f)).padBottom(14);w.row();
        for(int i=0;i<JekCheats.LABELS.length;i++){
            int id=i;
            w.add(button(JekCheats.text(i),"menuButton",b->{JekCheats.next(id);b.setText(JekCheats.text(id));})).width(480).height(53).padBottom(8);w.row();
        }
        w.add(button("Back","menuButton",b->hide())).width(220).height(48).padTop(12);
        w.show(stage);
    }
    private static void display(Stage stage){
        JekMenu w=new JekMenu(620,JekDesk.ON&&!JekDesk.PC?338:400);
        w.add(label("Display",null,1.2f)).padBottom(8);w.row();
        w.add(label("Now showing "+JekDisplay.now(),null,1f)).padBottom(14);w.row();
        Label note=label("",null,0.95f);
        if(!JekDesk.ON){w.add(button(JekDisplay.text(),"menuButton",b->{
            JekDisplay.next();b.setText(JekDisplay.text());note.setText("Used the next time you start the game.");
        })).width(480).height(54).padBottom(8);w.row();}
        if(JekDesk.PC){w.add(button(JekDisplay.windowText(),"menuButton",b->{
            JekDisplay.nextWindow();b.setText(JekDisplay.windowText());note.setText("Used the next time you start the game.");
        })).width(480).height(54).padBottom(8);w.row();}
        w.add(button(JekDisplay.artText(),"menuButton",b->{
            if(!JekDisplay.hasArt()){note.setText("The enhanced art is not installed.");return;}
            JekDisplay.nextArt();b.setText(JekDisplay.artText());note.setText("Changed now.");
        })).width(480).height(54).padBottom(8);w.row();
        w.add(note).height(30);w.row();
        w.add(button("Back","menuButton",b->hide())).width(220).height(48).padTop(8);
        w.show(stage);
    }
    private static void row(Table list,JekTrophies.Trophy t){
        boolean got=JekTrophies.earned(t),secret=t.hidden()&&!got;
        Table r=new Table();r.setTouchable(Touchable.valueOf("enabled"));clicked(r,()->{});
        Image cup=new Image(cup(t.grade()));if(!got)cup.setColor(0.35f,0.35f,0.35f,0.55f);
        r.add(cup).width(48).height(48).padRight(16);
        Color c=got?null:Color.GRAY;
        Label text=label(secret?"Keep playing to reveal it.":t.text(),c,1.15f);text.setWrap(true);
        Table words=new Table();
        words.add(label(secret?"Hidden trophy":t.name(),c,1.35f)).left().expandX().fillX();words.row();
        words.add(text).left().width(760);
        r.add(words).width(760);
        r.add(label(got?t.date():"",c,1.1f)).width(130);
        list.add(r).width(980).pad(9);list.row();
    }
    private static final Texture[] cups=new Texture[4];
    /** A trophy cup drawn in the grade's colour, with three samples a side per pixel. */
    private static Texture cup(int grade){
        if(cups[grade]!=null)return cups[grade];
        int[] rgb={0xce804e,0xbac0cc,0xeab63c,0xa8c6ea};int size=48;
        Pixmap m=new Pixmap(size,size,Pixmap$Format.RGBA8888);
        for(int py=0;py<size;py++)for(int px=0;px<size;px++){
            float cover=0,light=0;
            for(int s=0;s<9;s++){
                float x=(px+(s%3+0.5f)/3)/size*2-1,y=(py+(s/3+0.5f)/3)/size*2-1,ax=Math.abs(x);
                boolean bowl=y>-0.85f&&y<0.2f&&ax<0.55f*Math.sqrt(1-Math.pow(Math.max(0,(y+0.45f)/0.65f),2));
                double ring=Math.hypot(ax-0.55f,(y+0.45f)*1.1f);
                boolean handle=ring<0.33&&ring>0.2;
                boolean stem=y>=0.15f&&y<0.6f&&ax<0.09f+0.12f*Math.max(0,y-0.3f);
                boolean base=y>=0.55f&&y<0.85f&&ax<(y<0.68f?0.3f:0.46f);
                if(!(bowl||handle||stem||base))continue;
                cover++;light+=bowl?(x<-0.2f&&x>-0.36f?1.25f:x>0.25f?0.8f:1):base?0.95f:0.75f;
            }
            if(cover==0)continue;
            light/=cover;int out=0;
            for(int shift=16;shift>=0;shift-=8)out=out<<8|Math.min(255,(int)((rgb[grade]>>shift&255)*light));
            m.drawPixel(px,py,out<<8|(int)(255*cover/9));
        }
        cups[grade]=new Texture(m);cups[grade].setFilter(Texture$TextureFilter.valueOf("Linear"),Texture$TextureFilter.valueOf("Linear"));m.dispose();
        return cups[grade];
    }
    private static NinePatchDrawable card(){
        int size=40,radius=16;Pixmap m=new Pixmap(size,size,Pixmap$Format.RGBA8888);
        for(int y=0;y<size;y++)for(int x=0;x<size;x++){
            float dx=Math.max(0,Math.max(radius-x-0.5f,x+0.5f-(size-radius))),dy=Math.max(0,Math.max(radius-y-0.5f,y+0.5f-(size-radius)));
            float edge=Math.max(0,Math.min(1,radius-(float)Math.hypot(dx,dy)+0.5f));
            m.drawPixel(x,y,0x1b1d2600|(int)(235*edge));
        }
        Texture t=new Texture(m);m.dispose();return new NinePatchDrawable(new NinePatch(t,16,16,16,16));
    }
    private static void trophies(Stage stage){
        JekMenu w=new JekMenu(1100,Math.min(900,stage.getHeight()-60));
        int got=JekTrophies.count(),all=JekTrophies.ALL.size();
        w.add(label("Trophies   "+got+" / "+all+"   ("+100*got/all+"%)",null,1.4f)).padBottom(10);w.row();
        Table list=new Table();list.top();
        row(list,JekTrophies.MASTER);
        for(JekTrophies.Trophy t:JekTrophies.ALL)if(JekTrophies.earned(t))row(list,t);
        for(JekTrophies.Trophy t:JekTrophies.ALL)if(!JekTrophies.earned(t))row(list,t);
        ScrollPane pane=new ScrollPane(list);pane.setFadeScrollBars(false);pane.setScrollingDisabled(true,false);
        w.add(pane).width(1040).height(Math.min(740,stage.getHeight()-230));w.row();
        w.add(button("Back","menuButton",b->hide())).width(220).height(48).padTop(10);
        w.show(stage);
    }

    /** The card for a trophy just earned: slides in at the top right, then away. */
    static void drawToast(SpriteBatch batch,int width,int height,long nanos){
        if(toast==null){
            JekTrophies.Trophy t=JekTrophies.toShow.poll();if(t==null)return;
            if(cardBack==null)cardBack=card();
            toast=new Table();toast.setBackground(cardBack);
            toast.add(new Image(cup(t.grade()))).width(64).height(64).padRight(18);
            Table words=new Table();
            words.add(white("Trophy earned",0.95f,Color.LIGHT_GRAY)).left();words.row();words.add(white(t.name(),1.5f,Color.WHITE)).left();
            toast.add(words).left().expandX();toast.pack();
            toast.setSize(Math.max(520,toast.getPrefWidth()+56),108);toast.validate();toastStart=nanos;
        }
        float age=(nanos-toastStart)/1e9f,away=Math.max(0,Math.max(1-age/0.4f,(age-5.1f)/0.4f));
        if(age>5.5f){toast=null;return;}
        toast.setPosition(width-48-toast.getWidth()+away*away*(toast.getWidth()+60),height-48-toast.getHeight());
        batch.begin();toast.draw(batch,1);batch.end();
    }
    private static NinePatchDrawable cardBack;
    private static Label white(String text,float scale,Color c){
        Label l=new Label(text,new Label$LabelStyle(net.fdgames.assets.GameAssets.V,c));l.setFontScale(scale);return l;
    }
}
