import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import java.util.*;
import net.fdgames.GameLevel.GameLevel;
import net.fdgames.GameWorld.GameData;
import net.fdgames.Helpers.*;
import net.fdgames.ek.*;

/** Names controller buttons where the game names keys, places its message line, and does quick save and load. */
final class JekHints {
    static final int QUICKSAVE=252;
    private static final float HOLD=0.5f;
    private static KeyboardConfig named;
    private static Stage placed;
    private static float held;
    private static boolean spent;

    private static ControllerCommand name(ControllerCommand c,String button){
        ControllerCommand n=new ControllerCommand(c.type,c.id){@Override public String toString(){return JekInput.mouse?c.type==null?"":c.toString():JekDesk.ON&&!button.equals("Square")&&!button.equals("Triangle")?JekDesk.button(button):button;}};
        n.povIndex=c.povIndex;return n;
    }
    static void frame(Stage stage){
        KeyboardConfig k=Settings.b;
        if(k!=null&&k!=named){
            k.interact=name(k.interact,"R2");k.map=name(k.map,"Touchpad");k.character=name(k.character,"L2");
            k.quicksave=name(k.quicksave,"L3");k.attack=name(k.attack,"Cross");k.invTake=name(k.invTake,"R2");k.invDrop=name(k.invDrop,"Square");named=k;
        }
        if(stage!=null&&stage!=placed){place(stage);alwaysShow();placeNotice();}
        itemButtons();dropChoice();JekHud.frame(stage);
    }
    static com.badlogic.gdx.scenes.scene2d.Actor interact;
    /** The game shows [R2] beside the interact icon and on Take All only under the mouse; without one, they always show. */
    private static void alwaysShow(){
        try{
            var ui=net.fdgames.UI.P.a();
            Object icons=field(ui.getClass(),"ac").get(ui),take=field(ui.g.getClass(),"aW").get(ui.g);
            Object first=java.lang.reflect.Array.get(icons,0);
            interact=(com.badlogic.gdx.scenes.scene2d.Actor)first;JekPick.use(icons);
            // Both classes keep the font they first saw, which is the game's.
            if(net.fdgames.assets.GameAssets.ab instanceof JekPadFont f){field(net.fdgames.UI.M.class,"i").set(null,f);field(take.getClass(),"e").set(null,f);}
            field(first.getClass(),"j").setBoolean(first,true);field(take.getClass(),"a").setBoolean(take,true);
        }catch(ReflectiveOperationException|RuntimeException e){OriginalGameBootHost.log("button hints "+e);}
    }
    private static java.lang.reflect.Field main,second,all,over,slots,gold;
    /** The two buttons under an item: Buy, Equip, Use, Take, Unequip; and Sell, Drop, Store. The game makes them anew at times. */
    static net.fdgames.UI.H itemButton(boolean first){
        try{
            if(main==null){
                Class<?> w=Class.forName("net.fdgames.UI.a.e");main=field(w,"ay");second=field(w,"az");all=field(w,"aW");slots=field(w,"aP");gold=field(w,"aU");over=field(net.fdgames.UI.H.class,"a");
            }
            var window=net.fdgames.UI.P.a().g;
            return window==null||!window.isVisible()?null:(net.fdgames.UI.H)(first?main:second).get(window);
        }catch(ReflectiveOperationException|RuntimeException e){return null;}
    }
    private static final ControllerCommand TRIANGLE=name(new ControllerCommand(),"Triangle");
    /** The small Take beside the gold of a crate or a fallen enemy; the game shows it only when there is gold. */
    static net.fdgames.UI.H goldButton(){
        itemButton(true);
        try{var w=net.fdgames.UI.P.a().g;return w==null||!w.isVisible()?null:(net.fdgames.UI.H)gold.get(w);}
        catch(ReflectiveOperationException|RuntimeException e){return null;}
    }
    static boolean usable(boolean first){var b=itemButton(first);return b!=null&&b.isVisible()&&!b.isDisabled();}
    private static void itemButtons(){
        try{for(int i=0;i<2;i++){var b=itemButton(i==0);if(b!=null){
                over.setBoolean(b,!b.isDisabled());
                // The word keeps clear of the button's name at the left end.
                float room=b.isDisabled()?0:i==0?34:30;Cell c=b.getCell(b.getLabel());
                if(c!=null&&c.getPadLeft()!=room){c.padLeft(room);b.invalidate();}
            }}
            var t3=goldButton();
            if(t3!=null){
                over.setBoolean(t3,!JekInput.mouse);t3.a(TRIANGLE);Cell c=t3.getCell(t3.getLabel());
                if(c!=null&&c.getPadLeft()!=34){c.padLeft(34).padRight(10);t3.invalidateHierarchy();}
            }
            // Take All has R2 only while no item is chosen.
            var g=net.fdgames.UI.P.a().g;if(g!=null&&all.get(g) instanceof net.fdgames.UI.H t)over.setBoolean(t,g.d());}
        catch(ReflectiveOperationException e){OriginalGameBootHost.log("item buttons "+e);}
    }
    private static java.lang.reflect.Field chosen,quickWindow;
    /** Closing all windows leaves the game waiting for an item: the next one touched would land in the quick slot. */
    private static void dropChoice(){
        try{
            if(quickWindow==null){Class<?> c=Class.forName("net.fdgames.UI.a.U");chosen=field(c,"a");quickWindow=field(c,"k");}
            if(chosen.getInt(null)<0)return;
            var w=(com.badlogic.gdx.scenes.scene2d.Actor)quickWindow.get(null);
            if(w==null||w.getStage()==null||!w.ancestorsVisible())chosen.setInt(null,-1);
        }catch(ReflectiveOperationException e){OriginalGameBootHost.log("quick slot choice "+e);}
    }
    static boolean slotChosen(Object quickSlots){
        try{if(chosen==null)chosen=field(quickSlots.getClass(),"a");return chosen.getInt(null)>=0;}
        catch(ReflectiveOperationException e){return false;}
    }
    static com.badlogic.gdx.scenes.scene2d.Actor firstBackpackSlot(){
        try{itemButton(true);return ((com.badlogic.gdx.scenes.scene2d.Actor[])slots.get(net.fdgames.UI.P.a().g))[0];}
        catch(ReflectiveOperationException|RuntimeException e){return null;}
    }
    /** "Available Skill Points!" was drawn across the health bar; it goes below the bars, beside the portrait. */
    private static void placeNotice(){
        try{
            var ui=net.fdgames.UI.P.a();
            ((com.badlogic.gdx.scenes.scene2d.Actor)field(ui.getClass(),"ay").get(ui)).getParent().setPosition(125,960);
        }catch(ReflectiveOperationException|RuntimeException e){OriginalGameBootHost.log("notice "+e);}
    }
    private static java.lang.reflect.Field field(Class<?> c,String n)throws ReflectiveOperationException{var f=c.getDeclaredField(n);f.setAccessible(true);return f;}
    /** The one-line messages at the bottom: larger, and centred on the screen just above the quick items. */
    private static void place(Stage stage){
        Object[] a=stage.getRoot().getChildren().a;int n=stage.getRoot().getChildren().b;
        for(int i=0;i<n;i++)if(a[i].getClass()==Table.class){
            Table t=(Table)a[i];
            if(t.getChildren().b!=1||!(t.getChildren().a[0] instanceof Label l)||l.getLabelAlign()!=9||t.getWidth()!=0)continue;
            l.setAlignment(1);l.setFontScale(1.6f);
            t.center();t.getCell(l).pad(0).width(stage.getWidth()*0.8f).height(60).center();
            t.setPosition(stage.getWidth()/2,118);t.invalidate();
            placed=stage;OriginalGameBootHost.log("message line placed");return;
        }
    }
    /** L3 or R3 held for half a second, as in the FreeDink port. Returns true in the one frame that should quick save. */
    static boolean quick(boolean save,boolean load,boolean free,float dt){
        if(save==load){held=0;spent=false;return false;}
        held+=dt;
        if(spent||held<HOLD)return false;
        spent=true;
        if(!free)return false;
        GameData d=GameData.a();if(d==null||d.player==null)return false;
        if(save){
            if(d.p()){GameConsole.a("You can't quick save in this difficulty");return false;}
            return true;
        }
        if(!Gdx.files.local(Serializer.a(d.slot,2)).exists()){GameConsole.a("There is no quick save yet");return false;}
        OriginalGameBootHost.log("quick load slot "+d.slot);
        GameLevel.b(false);Serializer.c(d.slot,2);
        return false;
    }

    // Tips that explain the mouse and keyboard, in the columns EN, SP and PT of the game's text table.
    private static final String[][] TIPS={
        {"CHOOSE_SLOT_SLOT",
         "Now choose an item from your backpack and press Cross",
         "Ahora elige un objeto de tu mochila y pulsa Cruz",
         "Agora escolha um item da sua mochila e pressione X"},
        {"HELP_MOVEMENT",
         "Welcome to the Kingdoms, adventurer! <p><p>Move with the [BLUE]left stick[]. Press the [BLUE]touchpad[] to open the map, and [BLUE]L2[] to open your character and inventory.",
         "¡Bienvenido a los Reinos, aventurero! <p><p>Muévete con el [BLUE]joystick izquierdo[]. Pulsa el [BLUE]panel táctil[] para abrir el mapa y [BLUE]L2[] para abrir tu personaje e inventario.",
         "Bem-vindo aos Reinos, aventureiro! <p><p>Mova-se com o [BLUE]analógico esquerdo[]. Pressione o [BLUE]touchpad[] para abrir o mapa e [BLUE]L2[] para abrir seu personagem e inventário."},
        {"HELP_ATTACK_DESKTOP",
         "Press [BLUE]Cross[] to attack. You will turn to the closest enemy in weapon range. Hold the button to keep attacking.",
         "Pulsa [BLUE]Cruz[] para atacar. Te girarás hacia el enemigo más cercano al alcance de tu arma. Mantén pulsado para seguir atacando.",
         "Pressione [BLUE]X[] para atacar. Você se vira para o inimigo mais próximo ao alcance da sua arma. Segure para continuar atacando."},
        {"HELP_INTERACTION_DESKTOP",
         "Remember when they taught you to never talk to strangers nor pick up things you find on the ground? Well, turns out in this game you can, and should.<p><p>Get close to people or items, and an icon [BLUE]will appear on the upper right[] corner of the screen. [BLUE]Press R2[] to interact.",
         "Recuerdas cuando te enseñaron a no hablar con extraños ni coger cosas del suelo? Bueno, pues en este juego sí puedes. Y debes.<p><p> Acércate a personas u objetos, un icono [BLUE]aparecerá en la esquina superior derecha[]. Pulsa [BLUE]R2[] para interactuar.",
         "Lembra quando ensinaram você a não falar com estranhos nem pegar coisas do chão? Bem, neste jogo você pode. E deve.<p><p>Aproxime-se de pessoas ou objetos e um ícone [BLUE]aparece no canto superior direito[]. Pressione [BLUE]R2[] para interagir."},
        {"HELP_SAVE_DESKTOP",
         "This looks like a good time to [BLUE]save your game[]. Exiled Kingdoms can be pretty deadly, so save often! <p><p>Hold [BLUE]L3[] to quick save and [BLUE]R3[] to load it, or use [BLUE]Options, then Save[]. Remember, [BLUE]in dungeons[], you can only save if you exit.",
         "Este parece un buen momento para [BLUE]guardar el juego[]. Exiled Kingdoms es letal, así que ¡guarda a menudo! <p><p>Mantén [BLUE]L3[] para guardar rápido y [BLUE]R3[] para cargar, o usa [BLUE]Options y Guardar[]. Recuerda que [BLUE]en las mazmorras[] sólo puedes guardar si sales.",
         "Este parece um bom momento para [BLUE]salvar o jogo[]. Exiled Kingdoms é letal, então salve sempre! <p><p>Segure [BLUE]L3[] para salvar rápido e [BLUE]R3[] para carregar, ou use [BLUE]Options e Salvar[]. Lembre-se: [BLUE]nas masmorras[] só é possível salvar ao sair."},
        {"HELP_SAVE_DESKTOP_CASUAL",
         "This looks like a good time to [BLUE]save your game[]. Exiled Kingdoms can be pretty deadly, so save often! <p><p>Hold [BLUE]L3[] to quick save and [BLUE]R3[] to load it, or use [BLUE]Options, then Save[] for more options.",
         "Este parece un buen momento para [BLUE]guardar el juego[]. Exiled Kingdoms es letal, así que ¡guarda a menudo! <p><p>Mantén [BLUE]L3[] para guardar rápido y [BLUE]R3[] para cargar, o usa [BLUE]Options y Guardar[].",
         "Este parece um bom momento para [BLUE]salvar o jogo[]. Exiled Kingdoms é letal, então salve sempre! <p><p>Segure [BLUE]L3[] para salvar rápido e [BLUE]R3[] para carregar, ou use [BLUE]Options e Salvar[]."}};
    static String texts(String table){
        if(JekDesk.PC)return table; // the game's own tips are about mouse and keyboard
        String[] lines=table.split("\n",-1);int changed=0;
        java.util.List<String> head=Arrays.asList(lines[0].replace("\r","").split("\t"));
        int[] at={head.indexOf("EN"),head.indexOf("SP"),head.indexOf("PT")};
        for(int i=1;i<lines.length;i++){
            int tab=lines[i].indexOf('\t');if(tab<0||!lines[i].startsWith("HELP_")&&!lines[i].startsWith("CHOOSE_SLOT_SLOT\t"))continue;
            String key=lines[i].substring(0,tab);if(key.equals("HELP_ATTACK_DESKTOP2"))key="HELP_ATTACK_DESKTOP";
            for(String[] tip:TIPS)if(tip[0].equals(key)){
                String[] c=lines[i].split("\t",-1);
                for(int k=0;k<3;k++)if(at[k]>0&&at[k]<c.length)c[at[k]]=JekDesk.tip(tip[k+1])+(at[k]==c.length-1&&c[at[k]].endsWith("\r")?"\r":"");
                lines[i]=String.join("\t",c);changed++;
            }
        }
        OriginalGameBootHost.log("controller tips "+changed);
        return String.join("\n",lines);
    }
    private static Object[] repaired;
    /**
     * The game's item loader compares texts with == "". On Java 8, for which it was written, an empty column of a line
     * was a new String and every item got its requirements; since Java 15 an empty column is the
     * constant itself, and the game would stop with a NullPointerException on the first potion in a quick slot.
     */
    static void repairItems(){
        try{
            java.lang.reflect.Field f=net.fdgames.Rules.Rules.class.getDeclaredField("l");f.setAccessible(true);
            net.fdgames.Rules.Item[] all=(net.fdgames.Rules.Item[])f.get(null);
            if(all==null||all==repaired||all.length==0||all[all.length-1]==null)return;
            int n=0;
            for(net.fdgames.Rules.Item i:all)if(i!=null){
                if(i.requisites==null){i.requisites=new net.fdgames.GameLogic.PlayerRequirements("");n++;}
            }
            repaired=all;OriginalGameBootHost.log("items completed "+n+" of "+all.length);
        }catch(ReflectiveOperationException e){repaired=new Object[0];OriginalGameBootHost.log("items not completed "+e);}
    }
    private JekHints(){}
}
