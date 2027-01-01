import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import net.fdgames.GameWorld.GameData;
import net.fdgames.UI.*;

/** The question "How many units?": left and right change it by 1, up and down by 10, Cross is OK and Circle is Cancel. */
final class JekAmount {
    private static final int MOST=999; // the game stops at 20; its piles have no limit of their own
    private static java.lang.reflect.Field bar;

    private static Slider slider(aS q)throws ReflectiveOperationException{
        if(bar==null){bar=aS.class.getDeclaredField("e");bar.setAccessible(true);}
        return (Slider)bar.get(q);
    }
    /** 0 is OK, 1 is Cancel. */
    static Actor button(aS q,int n){return (Actor)((Object[])q.getButtonTable().getChildren().a)[n];}
    static void change(aS q,int by){
        try{Slider s=slider(q);s.setValue(Math.max(s.getMinValue(),Math.min(s.getMaxValue(),s.getValue()+by)));}
        catch(ReflectiveOperationException e){OriginalGameBootHost.log("amount "+e);}
    }
    /** Buying: as many as the gold pays for. The game gives the goods before it takes the gold, so never more than that. */
    static void open(aS q){
        try{
            Slider s=slider(q);
            if(!q.getClass().getName().equals("net.fdgames.UI.a.u")||s.getMaxValue()!=20)return;
            Object window=P.a().g;Class<?> w=window.getClass();
            var item=w.getDeclaredMethod("c",w);var price=w.getDeclaredMethod("b",w,int.class);item.setAccessible(true);price.setAccessible(true);
            var player=GameData.a().player;
            int each=(int)((Integer)price.invoke(null,window,item.invoke(null,window))*net.fdgames.Rules.SkillActions.a(player.sheet));
            if(each<=0)return;
            s.setRange(1,Math.max(20,Math.min(MOST,player.Y()/each)));
        }catch(ReflectiveOperationException|RuntimeException e){OriginalGameBootHost.log("amount "+e);}
    }
    private JekAmount(){}
}
