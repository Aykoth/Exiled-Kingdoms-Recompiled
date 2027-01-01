import java.util.*;
import net.fdgames.GameEntities.Character;
import net.fdgames.GameEntities.CharacterSheet.*;
import net.fdgames.GameEntities.Final.NPC;
import net.fdgames.GameEntities.Helpers.*;
import net.fdgames.GameLevel.*;
import net.fdgames.GameLogic.ScriptedAction;
import net.fdgames.GameWorld.*;
import net.fdgames.Helpers.FDUtils;
import net.fdgames.Rules.SkillActions;
import net.fdgames.TiledMap.Objects.Transition;

/** Rules of the Sorrow mod 7.6 that the original game does not have. Called from the places SorrowPatch adds to the game's own classes. */
public final class JekSorrow{
    /** The skill's name on the screen. The mod's spelling has to stay in its files: skills are found by it. */
    public static String name(String n){
        return n==null?null:switch(n){
            case "Fyre Mastery"->"Fire Mastery";case "Guardian Wof"->"Guardian Wolf";case "Summonerr"->"Summoner";
            case "Appearance Darkness"->"Appearance of Darkness";case "Invocation Doom"->"Invocation of Doom";case "Response Evil"->"Response of Evil";
            default->n;};
    }

    private JekSorrow(){}

    // ---- spells: one list per skill level, each entry "creature level seconds [how many]"
    private static final Map<String,String[]> SUMMONS=new HashMap<>();
    private static void s(String skill,String... levels){SUMMONS.put(skill,levels);}
    static{
        s("guardian_wolf","dire_wolf 7 300","white_wolf 10 300","spirit_wolf 13 300","spirit_wolf2 15 300");
        s("appearance_darkness","skeleton_envoy_2 15 300","winged_shadow 10 300","worg 18 300");
        s("dark_call","skeleton_warrior 8 300","vengeful_wraith 13 300","living_corpse 13 300");
        s("shock_mastery","shock_elemental_1 7 180","shock_elemental_2 10 180","shock_elemental_3 13 180");
        s("invocation_doom","little_regent 15 90","phantom_dragon 18 90","D11_greater_demon 26 90");
        s("fyre_mastery","fire_elemental_1 7 180","fire_elemental_2 10 180","fire_elemental_3 13 180");
        s("icy_mastery","ice_elemental_1 7 180","ice_elemental_2 10 180","ice_elemental_3 13 180");
        s("dark_will","white_ghost 7 180","plush_beast 15 180","star_rider 18 180 3");
        s("response_evil","tiny_shadow 7 120","phantom_tiger 13 120","bat 15 120 6");
        s("evil_manifestation","watcher 7 180","wild_werewolf 18 180","illusory_bro1 10 180 3;illusory_bro2 10 180 4");
        s("sexual_mania","succubus 10 300","succubus2 12 300","lorette_1 15 300 4;lorette_2 15 300;lorette_3 15 300;lorette_4 15 300;lorette_5 15 300");
        s("necromancy","ghost 7 300","wraith 10 300","vengeful_wraith 13 300","black_ghost 16 300");
    }
    /** The end of a cast: does the work of the spells the original game does not know. */
    public static void cast(Character c){
        String id=c.spell_id.toLowerCase(Locale.ENGLISH);String[] levels=SUMMONS.get(id);if(levels==null)return;
        int level=c.sheet.skillSet.c(id);
        if(level>0&&level<=levels.length)summon(c,levels[level-1],0);
        c.sheet.skillSet.e(id);
    }
    private static void summon(Character c,String list,int seconds){
        for(String one:list.split(";")){
            String[] p=one.split(" ");
            for(int n=p.length>3?Integer.parseInt(p[3]):1;n>0;n--)SkillActions.a(c,p[0],Integer.parseInt(p[1]),seconds>0?seconds:Integer.parseInt(p[2]));
        }
    }
    /** The player's own wolf: a fourth level, and the first lasts three minutes. */
    public static void wolf(Character c){
        SkillSet s=c.sheet.skillSet;if(!c.h(s.g("guardian_wolf"),2f))return;
        int level=s.c("guardian_wolf");if(level>0&&level<5)summon(c,SUMMONS.get("guardian_wolf")[level-1],level==1?180:0);
        s.e("guardian_wolf");
    }
    /** A skill button was pressed. */
    public static void button(String skill){
        if("necromancy".equals(skill)&&GameLevel.a().sheet.skillSet.h(skill))GameLevel.a().a(skill,1f);
    }
    public static boolean spell(boolean known,String skill){return known||"necromancy".equals(skill);}

    // ---- what enemies and companions do in a fight
    private static boolean chance(int percent){return FDUtils.b(1,100)<percent;}
    private static boolean ready(NPC n,String skill,int percent){return n.sheet.skillSet.h(skill)&&chance(percent);}
    private static final String[] SPELLS={"lesser_summoning","fire_mastery","ice_mastery","earth_mastery","ice_storm","disintegrate","mage_armor","guardian_wolf","appearance_darkness","battle_prayer","evasion",
        "invocation_doom","turn_undead","dark_call","sacred_fire","shock_mastery","fyre_mastery","icy_mastery","dark_will","response_evil","evil_manifestation","sexual_mania"};
    private static final int[] CHANCES={10,10,10,10,15,10,15,10,15,15,15,15,15,15,15,10,10,10,10,10,10,10};
    public static void fight(NPC n){
        boolean ranged=n.m();
        if(!ranged&&ready(n,"flurry",20))SkillActions.H(n);
        if(ranged&&ready(n,"rapid_fire",20))SkillActions.G(n);
        if(ready(n,"disintegrate",12))n.a("disintegrate",1f);
        int role=n.sheet.stats.c().ordinal(); // warrior, rogue, cleric, mage
        if(role==1){if(!ranged&&ready(n,"stab",10))SkillActions.F(n);return;}
        if(role!=2&&role!=3)return;
        if(ready(n,"heal_wounds",46)){Character hurt=hurt(n);if(hurt!=null){n.a("heal_wounds",1f);n.h(hurt.aj());return;}}
        if(n.sheet.D()>.15f&&ready(n,"holy_shield",50)){SkillActions.u(n);return;}
        if(!ranged&&ready(n,"arbenos_might",20)){n.a("arbenos_might",1f);return;}
        for(int i=0;i<SPELLS.length;i++)if(ready(n,SPELLS[i],CHANCES[i])){n.a(SPELLS[i],1f);return;}
        if(n.sheet.skillSet.h("lightning_bolt")&&FDUtils.b(1,300)<15)n.a("lightning_bolt",1f);
        else if(n.sheet.skillSet.h("fireball")&&FDUtils.b(1,300)<12)n.a("fireball",1f);
    }
    private static Character hurt(NPC n){
        if(n.sheet.D()>.5f)return n;
        if(n.W()&&GameLevel.a().sheet.D()>.5f)return GameLevel.a();
        for(NPC o:GameLevelData.g())if(!o.as()&&o.x-n.x<224&&o.y-n.y<224&&!GameWorld.c.a(n.ai(),o.ai())&&o.sheet.D()>.5f)return o;
        return null;
    }

    // ---- new companions
    private static boolean ours(String id){return id.equalsIgnoreCase("durak")||id.equalsIgnoreCase("durak2")||id.equalsIgnoreCase("sansa2");}
    public static boolean companion(boolean known,String id){return known||ours(id);}
    public static void equip(NPC n){
        String id=n.spawn_id.toLowerCase(Locale.ENGLISH);if(!ours(id)||GameData.a().party.c(id))return;
        CharacterSheet s=n.sheet;CharacterInventory i=s.inventory;String skills;
        if(id.equals("sansa2")){i.slot_ring=3019;i.slot_body=314;i.slot_feet=324;i.slot_mainhand=362;skills="lightning_bolt lightning_bolt mana_surge staff_mastery";}
        else if(id.equals("durak")){i.slot_ring=3015;i.slot_body=127;i.slot_offhand=193;i.slot_mainhand=606;skills="crusader crusader intervention guardian_wolf";}
        else{i.slot_ring=3020;i.slot_body=10451;i.slot_offhand=10452;i.slot_mainhand=605;skills="mana_surge mana_surge mage_armor mage_armor arcane_blade";}
        for(int k=0;k<8;k++)s.N();
        for(int trait:new int[]{4,3,3,5,5})s.p(trait);
        i.j();s.a(5);
        for(String skill:skills.split(" "))s.skillSet.d(skill);
    }
    /** The head picture of a companion drawn from parts; body is the picture chosen so far. */
    public static String head(String chosen,NPC n){
        return !ours(n.spawn_id)?chosen:"composite/"+n.c()+(n.spawn_id.equalsIgnoreCase("durak2")?"_head2":"_head");
    }
    public static void advance(Enum<?> type,String who){
        if(type==null||who==null||!type.name().equals("UpgradeCompanion")||!GameData.a().party.b())return;
        NPC n=GameData.a().party.c();if(n==null)return;
        String skills=switch(who.trim().toLowerCase(Locale.ENGLISH)){
            case "sansa2"->"arcanist mage_barrier shock_mastery precission_shots shock_ward summoner";
            case "durak"->"turn_undead body_development heavyhand summoner";
            case "durak2"->"body_development vampiric_blade arcane_blade massive_criticals combustion";
            default->"";};
        for(String skill:skills.split(" "))if(!skill.isEmpty())n.sheet.e(skill);
    }

    // ---- numbers and texts
    public static void bonus(SkillSet s){
        int level=s.c("massive_criticals2");if(level==1)s.bonusSet.critDamageModifier=700;if(level==2)s.bonusSet.critDamageModifier=1500;
    }
    private static final int[] TIMES={500,450,400,350,300,250,200,150,120};
    public static String text(String t){
        if(t==null||!t.contains("{LEVELx"))return t;
        int level=GameData.a().player.sheet.stats.j();for(int n:TIMES)t=t.replace("{LEVELx"+n+"}",""+level*n);return t;
    }
    public static boolean attribute(AttributesSet a,String name){return name.equals("toxic_elemental")?a.toxic_elemental:name.equals("spirit_elemental")&&a.spirit_elemental;}
    public static void attributes(AttributesSet a,String list){
        list=list.toLowerCase(Locale.ENGLISH);a.toxic_elemental=list.contains("[toxic_elemental]");a.spirit_elemental=list.contains("[spirit_elemental]");
    }
    public static String describe(String list,AttributesSet a){if((a.toxic_elemental||a.spirit_elemental)&&list.equals("None"))list="";return list+(a.toxic_elemental?"toxic_elemental ":"")+(a.spirit_elemental?"spirit_elemental ":"");}
    public static boolean element(CharacterSheet s,Enum<?> type){
        return type!=null&&(type.name().equals("Toxic")?s.a("toxic_elemental"):type.name().equals("Spirit")&&s.a("spirit_elemental"));
    }

    // ---- where Recall leads from the new areas. First match wins, as in the mod; the original game's own answers stay
    private static final String[] TOWNS={"K6 J10","E13 F13 C13","C8 C9 C9","N7 O7 O7","P8 P7 O8 R7 R6 P6 P7","P9 O9 O9","R9 R8 R10 S8 R8","P10 O10 O10","P11 P12 R11 R12 S11 P12","C6 C7 C7","M6 N6 O6 M7 O5 N6"};
    public static Transition recall(Transition t){
        String here=GameData.a().CurrentLevel;
        if(!t.area_id.isEmpty()||here.contains("E9_cave")||here.equals("G7_tomb")||net.fdgames.TiledMap.c.a().l)return t;
        for(String row:TOWNS){String[] p=row.split(" ");for(int i=0;i<p.length-1;i++)if(here.contains(p[i])){t.area_id=p[p.length-1];return t;}}
        return t;
    }
}
