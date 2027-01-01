import java.nio.file.Path;
import java.util.*;

/**
 * The game's 67 Steam achievements. The game decides when each one is earned and reports it through its
 * platform interface; this class keeps the record. They are stored with the save data, not on PSN.
 */
final class JekTrophies {
    static final int BRONZE=0,SILVER=1,GOLD=2,PLATINUM=3;
    private static final Set<String> SILVERS=Set.of("Dg","EA","IA","Ow","TA","JA","GQ","Ew","Jw","JQ","Iw","FQ","Bw","Hg","Fg","KA","Lg","Pg","RA","Sg","PQ","KQ","SQ","OA","Tg","QQ");
    private static final Set<String> GOLDS=Set.of("Dw","LQ","TQ","Rw","CA","Gg","Ig","Jg","LA","Tw","RQ","Sw","Qg","Rg","SA");
    record Trophy(String id,String name,String text,boolean hidden){
        int grade(){return this==MASTER?PLATINUM:GOLDS.contains(id)?GOLD:SILVERS.contains(id)?SILVER:BRONZE;}
        String date(){return java.time.Instant.ofEpochMilli(Long.parseLong(earned.getProperty(id))).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString();}
    }
    /** Earned by earning the other 67. Steam has no equivalent. */
    static final Trophy MASTER=new Trophy("platinum","Legend of the Exiled Kingdoms","Earn every other trophy.",false);
    private static final String PREFIX="CgkIg8PLzvILEAIQ";
    static final List<Trophy> ALL=new ArrayList<>();
    private static final Map<String,Trophy> BY_ID=new HashMap<>();
    private static final Set<String> unknown=new HashSet<>();
    static final ArrayDeque<Trophy> toShow=new ArrayDeque<>();
    private static Properties earned=new Properties();
    private static Path file;

    private static void add(boolean hidden,String... v){
        for(int i=0;i<v.length;i+=3){Trophy t=new Trophy(v[i],v[i+1],v[i+2],hidden);ALL.add(t);BY_ID.put(PREFIX+t.id,t);}
    }
    static{
        add(false,
            "AA","Level Up!","Reach level 2.",
            "Cw","Quester","Complete 1 quest. Town hall quests don't count for this achievement.",
            "Kw","Battle Master","Defeat 20 enemies.",
            "BQ","Battle Master - II","Defeat 100 enemies.",
            "Aw","Explorer","Visit 4 different outdoor areas.",
            "Lw","Gossip","Hear about 3 different rumors while drinking at taverns.",
            "Hw","Tourist","Visit one of the four capital towns of the Exiled Kingdoms.",
            "DA","Quester - II","Complete 6 different quests in the same game. Town hall quests don't count for this achievement.",
            "Fw","Party leader","Recruit one of the Companions available in the game. This doesn't include mercenaries for hire.",
            "AQ","Level Up! - II","Reach level 6.",
            "Bg","Battle Master - III","Defeat 500 enemies.",
            "FA","Master Explorer","Visit 12 different outdoor wild areas.",
            "HQ","Outsmart the greedy","Be smarter than a greedy trader that tries to take advantage of you.",
            "DQ","Quester - III","Complete 18 different quests in the same game. Town hall quests don't count for this achievement.",
            "Fg","Kingslayer","Kill one monster king.",
            "FQ","Legendary Explorer","Visit 25 different outdoor wild areas.",
            "Hg","To the Rescue!","In the same game, rescue to safety 4 people that were abducted or enslaved. This doesn't include companions, or yourself.",
            "Ag","Level Up! - III","Reach level 12.",
            "GA","Public Service","Complete successfully 5 Town Hall quests.",
            "Gw","Pilgrim","Visit 4 shrines of The Three in the same game, and learn some wisdom from each of them (Gain XP during conversation).",
            "Bw","Battle Master - IV","Defeat 2,500 enemies.",
            "KA","No place like home","Purchase or be granted a home of your own.",
            "Dg","Quester - IV","Complete 36 different quests in the same game. Town hall quests don't count for this achievement.",
            "EA","Level Up! - IV","Reach level 18.",
            "IA","Dragonslayer","Defeat a \"named\" Dragon or Wyvern.",
            "Ow","Returning customer","You've completed four quests given to you in Wizard Towers.",
            "TA","Deep Pockets","You crafted a legendary Bag of Holding. And thus the screams of a million voices demanding more inventory space might be calmed - partially.",
            "Tw","Cartographer","Visit 42 different outdoor wild areas.",
            "JA","Brother in Arms","As a Warrior, become a member of the Fighter's Guild. This organization of bodyguards and mercenaries has its main base in their keep in Freetown.",
            "GQ","Public Service - II","Complete successfully 15 Town Hall quests.",
            "Ew","Stop the Rage","Kill the three \"enraged\" monsters in the game.",
            "Dw","Quester - V","Complete 72 different quests in the same game. Town hall quests don't count for this achievement.",
            "Jw","Journeyman Wizard","You have become a member of the Mage's Guild, an organization which has its power base in the Thuramian capital of Icemist.",
            "JQ","House of Shadows","Become a member of the Seventh House, the powerful thieves' guild which operates through the Exiled Kingdoms.",
            "Lg","Veteran Pilgrim","Visit 9 shrines of The Three in the same game, and learn some wisdom from each of them (Gain XP during conversation).",
            "LQ","Level Up! - V","Reach level 25.",
            "Tg","Planeswalker","You visited another Plane of Existence and survived to tell the tale. It happened by accident, but hey, what counts is that you did it.",
            "TQ","Quester - VI","Complete 85 different quests in the same game. Town hall quests don't count for this achievement.",
            "Rw","World Savior","You saved the Exiled Kingdoms, and all you get is this lousy achievement. Oh well.",
            "Iw","Ordained of The Three","As a Cleric, enter the service of The Three in a temple, and become part of their Church. This organization's main power base is the High Temple in Nivarian.",
            "CA","Battle Master - V","Defeat 10,000 enemies.",
            "Gg","Public Service - III","Complete successfully 40 Town Hall quests.",
            "Ig","Why the Rush?","Complete the main quest of the game on Normal difficulty (or higher) before day 180.",
            "Jg","Epic Plumber","You completed the Sewer of Horrors quest in Hard or Ironman difficulty. Mario and Luigi couldn't have done it better!",
            "LA","Hardcore!","You completed the game in Hard or Ironman difficulty. This wasn't your first RPG, was it?");
        add(true,
            "Cg","Companion: Grissenda","Grissenda the warrior joined your party as companion.",
            "CQ","Companion: Adaon","You rescued Adaon the Rogue, and made him join your party.",
            "HA","Lannegar Hero","Thanks to your actions, the Lannegar Mine was reopened.",
            "IQ","Kingsbridge Hero","You stopped the orc tribe threatening Kingsbridge.",
            "NA","Companion: Hirge","Hirge the Cleric joined your party.",
            "Qw","Played 25 hours with the same character","Not bad, but hardly enough to scratch the surface! Also this doesn't include time lost in deaths and reloads, so you played more.",
            "Mw","Jabal Hero","You defeated the evil druids in Jabal Hills.",
            "QQ","Bank Robber!","You have successfully robbed a bank. You should be ashamed! It's supposed to be the other way around.",
            "OQ","New Anthur Hero","You eliminated the river poisoning.",
            "PA","F\u00f6gas Hero","You lifted the curse from the F\u00f6gas Forest, and made it safer at nights.",
            "Pg","Epic Restorer","You recovered 12 shards of the Eye of Tol and reconstructed the ancient artifact.",
            "RA","Played 50 hours with the same character","Usually this is where a standard RPG ends. But I bet you still have lots of things to do.",
            "Sg","Friend of Minotaurs","You forged a friendship with the King of Minotaurs. They still attack you, but it's their way to show appreciation.",
            "PQ","No respect for the elderly","You killed one of the most ancient creatures in the Exiled Kingdoms. For good or ill, time will tell.",
            "KQ","Guess who I just met...","You talked to a Living God.",
            "OA","Drama Queen","Triumph on the stage!",
            "SQ","The Ultimate Victory","You fought the ultimate battle between man and machine, and were victorious!",
            "RQ","Played 100 hours with the same character","You really want to do and see everything in this game, don't you?",
            "Sw","Peace Be With You","You walked into one of the most dramatic confrontations in the history of humanity, and resolved it without violence. You convinced the Magister of the Forsaken of the futility of his plan. Kids, don't try this at home!",
            "Qg","You were not supposed to... nevermind.","You defeated the Undermother without weakening her first and without any aid. Impressive!",
            "Rg","Played 250 hours with the same character","You are officially a citizen of the Exiled Kingdoms now.",
            "SA","Traveller","You have crossed a Deep Gate and visited another world. Please send a postcard!");
    }
    static void init(Path root,boolean sorrow){file=root.resolve(sorrow?"ps5-trophies-sorrow.properties":"ps5-trophies.properties");earned=JekCheats.load(file);}
    /** True only while the game's achievement checks run, so its other online features stay off. */
    static boolean checking;
    private static List<java.lang.reflect.Method> checks;
    private static long nextCheck;
    private static int failures;
    /** Runs the game's own seven checks every two seconds of play. */
    static void frame(boolean gameplay,long nanos){
        if(!gameplay||nanos<nextCheck)return;
        nextCheck=nanos+2_000_000_000L;
        checking=true;
        try{
            if(checks==null){
                checks=new ArrayList<>();
                for(String n:"e f g h i j k".split(" ")){
                    var m=net.fdgames.ek.GPGSUpdate.class.getDeclaredMethod(n);m.setAccessible(true);checks.add(m);
                }
            }
            for(var m:checks)m.invoke(null);
        }catch(Throwable x){if(failures++<10)OriginalGameBootHost.log("achievement check "+(x.getCause()==null?x:x.getCause()));}
        finally{checking=false;}
    }
    static boolean earned(Trophy t){return earned.containsKey(t.id);}
    static int count(){int n=0;for(Trophy t:ALL)if(earned(t))n++;return n;}
    /** The game calls this again for achievements it has already reported. */
    static void unlock(String id){
        Trophy t=BY_ID.get(id);
        if(t==null){if(unknown.add(id))OriginalGameBootHost.log("achievement without a Steam entry "+id);return;}
        if(earned(t))return;
        earned.setProperty(t.id,Long.toString(System.currentTimeMillis()));JekCheats.store(file,earned);
        OriginalGameBootHost.log("trophy "+t.name+" "+count()+"/"+ALL.size());
        toShow.add(t);
        if(count()==ALL.size()&&!earned(MASTER)){
            earned.setProperty(MASTER.id,Long.toString(System.currentTimeMillis()));JekCheats.store(file,earned);toShow.add(MASTER);
        }
    }
    private JekTrophies(){}
}
