import net.fdgames.UI.x;import java.lang.reflect.Field;import java.util.*;
/** Keeps quests from locking the player out. The player's own game file stays as it is: texts are corrected as the game reads them. */
public final class JekQuests{
    private JekQuests(){}
    /** file, what the game has, what it reads instead. Lines are never added or removed: the translations go by line number. */
    private static final String[][] FIXES={
        // The trader golem below the Lannegar mine is the only way to the Temple of the Sleepers.
        // His answers needed Intellect 1, and the game never said so.
        {"H10_mine_golem","SetVariable#trader_golem,30\tINT#1","SetVariable#trader_golem,30\t"},
        // The question that leads to the temple was used up when asked, even if his answer was not heard to its end.
        {"H10_mine_golem","VariableLower#golem_H10_locations,1","VariableLower#temple_sleepers,1"},
        // Asked about the medallions also when the fight with Azeran did not end as the game expects.
        {"H10_mine_golem","VariableGreater#like_father,90","VariableGreater#like_father,89"},
        // The Mathrisian Codex: without Intellect 3 the carving could never be read, and nothing else leads to the book.
        {"I3_corpse","\t4\t\t\tINT#3","\t4\t\t\t"},
        // The gas rooms in two tombs: without Awareness 2 or Adaon the way out was never offered. One holds an idol for The Collectionist.
        {"F11_tomb_wall","\t7\t\t\tAWA#2","\t7\t\t\t"},
        {"G7_tomb_statue","\t7\t\t\tAWA#2","\t7\t\t\t"},
        // An Odd Couple: with Intellect 0 only Hirge could see that the troll is human.
        {"D8_gurr","\t25\t\t\tINT#1","\t25\t\t\t"},
        // Three Versus Eleven: with Intellect below 3 and no Personality the governor could not even be paid. Hirge's own quest needs this one.
        {"NG_governor","\t37\t\t\tPER#1","\t37\t\t\t"},
        // A Mad Wizard: whoever left the storeroom before the werewolf was dead was never let in again.
        {"NG_sewer_merchant","NPCIsInParty#adaon,adaon;VariableEqual#mad_wizard,20","NPCIsInParty#adaon,adaon;VariableGreater#mad_wizard,19;VariableLower#mad_wizard,50"},
        // A Fair Deal: Janod called it off for good when he met Adaon. It now waits until the two have made peace.
        {"kingsbridge_wizard","SetVariable#fair_deal,110","SetVariable#fair_deal,10"},
        // He took 40 reputation with his first words, again at every meeting if the talk was not heard to its end.
        {"kingsbridge_wizard","decVariable#REP_thuram,40;decVariable#REP_wizardsguild,40;SetVariable#fair_deal","decVariable#REP_thuram,40;decVariable#REP_wizardsguild,40;SetVariable#mad_wizard,10;SetVariable#fair_deal"},
        {"kingsbridge_wizard","decVariable#REP_thuram,40;decVariable#REP_wizardsguild,40\"","decVariable#REP_thuram,40;decVariable#REP_wizardsguild,40;SetVariable#mad_wizard,10\""},
        {"kingsbridge_wizard","\tVariableGreater#mad_wizard,99\t","\tVariableGreater#mad_wizard,99;VariableEqual#fair_deal,100\t"},
        // A Mysterious Letter: the main story stopped for whoever did not carry the letter any more.
        {"magistrate_corpse","PlayerHasItem#2504;VariableLower#want_letter_back,100","VariableGreater#want_letter_back,39;VariableLower#want_letter_back,100"},
        // The house let nobody out who came back before the leader in the dungeon was met.
        {"NG_door_magistrate_exit","VariableGreater#want_letter_back,70","VariableGreater#want_letter_back,39"},
        // A Web of Terror: talking to Sargos again after the fight with Lady Xidar threw the quest back, and his barrier then closed for good.
        {"E9_sargos","\t2\t\t\t\r\n2\tA\tUm... Sure.","\t2\tVariableLower#web_terror,50\t\t\r\n2\tA\tUm... Sure."},
    };
    private static final Set<String> told=new HashSet<>();
    private static void tell(String s){if(told.add(s))OriginalGameBootHost.log("quest "+s);}
    static String text(String path,String s){
        if(path.startsWith("data/quests/")&&path.endsWith("/lost_kingdom.txt"))return ending(path,s,"lost_kingdom",6,"100","110","King M'dmoo is dead. Nobody is left to claim the crown of the Lost Kingdom.");
        if(path.startsWith("data/quests/")&&path.endsWith("/snake_gang.txt"))return ending(path,s,"snake_gang",SNAKE,"110","120","The Snake is dead, and so is the Chancellor of Friguld. Nobody is left to pay the reward.");
        if(!path.startsWith("data/conversations/")||!path.endsWith(".txt"))return s;
        String name=path.substring(19,path.length()-4);
        // The Snake's hideout never opened again for someone who left it in the middle of the fight.
        if(name.equals("G6_cave_gate")&&is("snake_gang")==80){
            String old="VariableEqual#snake_gang,50\t",now="VariableEqual#snake_gang,80\tSetVariable#TMP_grate,0";
            if(!s.contains(old))tell(name+": this game has other text, not changed");else{tell(name+": opens again for the fight");s=s.replace(old,now);}
        }
        // Her necklace was the only proof, and it is gone if it was left with her.
        if(name.equals("H6_chancellor")&&is("snake_gang")==90&&!owned(net.fdgames.GameWorld.GameData.a(),2614))s=now(name,s,"PlayerHasItem#2614","VariableEqual#snake_gang,90","the Snake's death is enough");
        // Three Versus Eleven: three people signed, but a letter that fell from a full backpack is gone and nobody signs twice.
        if(name.equals("NG_governor")&&is("three_versus_eleven")==23&&net.fdgames.GameWorld.GameData.a().backpack.c(2522)<3)
            s=now(name,s,"VariableEqual#three_versus_eleven,23;PlayerHasItems#2522,3","VariableEqual#three_versus_eleven,23","the three signatures count without the letters");
        // The Ark: the Control Module was not in its chest any more for someone who met the Forsaken first.
        int ark=name.equals("I3_ark_chest")?is("ark_lothasan"):0;
        if(ark>=71&&ark<=80&&!owned(net.fdgames.GameWorld.GameData.a(),2622)){
            s=now(name,s,"VariableLower#ark_lothasan,71","VariableLower#ark_lothasan,81","the Control Module is still in the chest");
            s=now(name,s,";SetVariable#ark_lothasan,71","","the debate stays where it was");
        }
        for(String[] f:FIXES)if(f[0].equals(name)){
            int at=s.indexOf(f[1]);
            if(at<0||s.indexOf(f[1],at+1)>=0){tell(name+": this game has other text, not changed: "+f[1]);continue;}
            s=s.substring(0,at)+f[2]+s.substring(at+f[1].length());tell(name+": corrected "+f[1]);
        }
        return s;
    }
    private static final int SNAKE=13;
    private static String now(String name,String s,String old,String better,String what){
        if(!s.contains(old)){tell(name+": this game has other text, not changed");return s;}
        tell(name+": "+what);return s.replace(old,better);
    }
    /** One more ending for the journal, in the game's own list and in the translations next to it, for a quest that had none for what happened. */
    private static String ending(String path,String s,String quest,int at,String last,String number,String end){
        List<String> lines=new ArrayList<>(List.of(s.split("\r\n",-1)));
        boolean own=path.equals("data/quests/"+quest+".txt");
        if(lines.size()<=at||own&&!lines.get(at).isBlank()||own&&!lines.get(at-1).startsWith(last+"\t")){tell(quest+": this game has other text, not changed");return s;}
        lines.set(at,own?number+"\t"+end+"\t"+end+"\t":end+"\t");if(lines.size()==at+1)lines.add("");
        return String.join("\r\n",lines);
    }
    private static int is(String variable){return net.fdgames.GameWorld.GameData.a().gameVariables.a(variable);}
    /** A map with a correction for the place the player's quests are in, or null for the game's own. Asked each time a map is set up. */
    static String map(String path){
        if(path.equals("data/tmx/H6_bank.tmx"))return bank(path);
        if(path.equals("data/tmx/D9_crypt.tmx"))return ironKings(path);
        try{
            List<String[]> changes=new ArrayList<>();
            if(path.equals("data/tmx/G9.tmx")){
                int mad=is("mad_wizard");
                // Janod stays in Kingsbridge until his deal is done, unless the player fought him.
                if(mad>=100&&mad<200&&is("fair_deal")!=100)changes.add(new String[]{"value=\"VariableLower#mad_wizard,100\"","value=\"VariableLower#fair_deal,100\"","Janod stays for his deal"});
            }
            // Told to forget about the temple, Hirge was nowhere to be found any more and never spoke of her dreams: no Ancient Seal.
            if(is("three_versus_eleven")==200&&HIRGE.contains(path)){
                changes.add(new String[]{"VariableEqual#three_versus_eleven,100;VariableLower#ancient_seal,10","VariableGreater#three_versus_eleven,99;VariableLower#ancient_seal,10","Hirge can speak of her dreams"});
                if(path.equals("data/tmx/NG.tmx"))changes.add(new String[]{"VariableGreater#restoring_faith,99;VariableLower#three_versus_eleven,100","VariableGreater#restoring_faith,99","Hirge is at the altar"});
            }
            if(path.equals("data/tmx/I3_ark.tmx")||path.equals("data/tmx/I3_ark3.tmx")){
                // A key card left in its crate was gone when the area was set up again, and with it the way on.
                var d=net.fdgames.GameWorld.GameData.a();
                if(is("ark1_barrier2_disabled")<1)for(String[] c:CARDS)if(c[0].equals(path)&&d.b(c[1])&&!owned(d,Integer.parseInt(c[2]))){
                    changes.add(new String[]{"\"items\" value=\""+c[3]+"\"","\"items\" value=\""+c[2]+"\"","a key card is still there"});
                    changes.add(new String[]{"value=\""+c[1]+"\"","value=\""+fresh(c[1])+"\"","a key card is still there"});
                }
            }
            // The Command Bridge locked the player in even without the Control Module, and nothing could be done there then.
            if(path.equals("data/tmx/I3_ark2.tmx")&&is("ark_lothasan")<81)
                changes.add(new String[]{"value=\"VariableLower#tmp_locked,1\"","value=\"VariableLower#tmp_locked,1;PlayerHasItem#2622\"","the bridge stays open without the Control Module"});
            if(changes.isEmpty())return null;
            String s=com.badlogic.gdx.Gdx.files.internal(path).readString("UTF-8");
            for(String[] c:changes){
                if(!s.contains(c[0])){tell(path+": this game has another map, not changed: "+c[2]);continue;}
                s=s.replace(c[0],c[1]);tell(path+": "+c[2]);
            }
            return s;
        }catch(RuntimeException noGameYet){return null;}
    }
    private static final String[][] CARDS={{"data/tmx/I3_ark.tmx","ark_crate1","2619","5070,5070,1022,2619"},{"data/tmx/I3_ark.tmx","ark_corpse_bluecard","2620","2620"},
        {"data/tmx/I3_ark.tmx","ark_corpse_orangecard","2628","2628"},{"data/tmx/I3_ark3.tmx","ark_corpse_greencard","2621","2621"}};
    /** A name for a container that was not opened yet: what has been opened once stays empty. */
    private static String fresh(String tag){
        int n=1;while(net.fdgames.GameWorld.GameData.a().b("JEK"+n+"_"+tag))n++;
        return "JEK"+n+"_"+tag;
    }
    private static final Set<String> HIRGE=Set.of("data/tmx/D11.tmx","data/tmx/E10_tower.tmx","data/tmx/FT.tmx","data/tmx/IM.tmx","data/tmx/NG.tmx","data/tmx/NI.tmx");
    /** Golden Cove Bank: after the robbery it was shut for good, with the first ruby key still inside for anyone who missed its chest. Open again until that chest is opened. */
    private static String bank(String path){
        try{
            if(is("snake_gang")!=110||net.fdgames.GameWorld.GameData.a().b("H6_bank_chest_5"))return null;
            String s=com.badlogic.gdx.Gdx.files.internal(path).readString("UTF-8"),never="<property name=\"conditions\" value=\"VariableEqual#false,1\"/>";
            for(String b:new String[]{"barrier1","barrier2"}){
                String old="<property name=\"tag\" value=\""+b+"\"/>";
                if(!s.contains(old)){tell("H6_bank: this game has another map, not changed");return null;}
                s=s.replace(old,never+old);
            }
            tell("H6_bank: open again, the ruby key is still inside");return s;
        }catch(RuntimeException noGameYet){return null;}
    }
    /** The tomb of the Iron Kings needs seven ruby keys, each exists once. One that cannot be had any more lies with its last bearer at the gate. */
    private static final int[] KEYS={2533,2527,2528,2534,2535,2525,2537},GATES={1908,1685,1458,1234,1010,787,562};
    private static final String[] CHESTS={"H6_bank_chest_5","","D11_abbey_chest2","IM_manor_chest","G13_sarcophagus1","D9_crypt_chest_key","C13_pits_corpse"};
    private static String ironKings(String path){
        try{
            var d=net.fdgames.GameWorld.GameData.a();StringBuilder extra=new StringBuilder();
            for(int k=0;k<7;k++){
                if(is("D9_crypt_unlock"+(k+1))>0||owned(d,KEYS[k]))continue;
                boolean lost=!CHESTS[k].isEmpty()&&d.b(CHESTS[k]); // opened, but the key was left in it: it is empty the next time
                int v;
                switch(k+1){
                    case 1:v=is("snake_gang");lost|=v==90||v==100||v==120;break; // the bank never opens to someone who ended the Snake
                    case 2:v=is("dont_shoot_messenger");lost|=v==110||is("honor_among_thieves")>=100;break; // Rolf died before he could offer it
                    case 4:lost|=is("IM_trap")<1&&is("ark_lothasan")>=70;break; // Greyrune no longer comes after the Ark
                    case 5:lost|=d.i("IM_torden")&&is("lady_night")<30;break; // nobody left to ask for help with the statue
                }
                if(lost)extra.append(corpse(k+1,KEYS[k],668,GATES[k]-20));
            }
            if(extra.length()==0)return null;
            String s=com.badlogic.gdx.Gdx.files.internal(path).readString("UTF-8"),old="<object id=\"151\"";
            int at=s.indexOf(old);if(at<0||s.indexOf(old,at+1)>=0){tell("D9_crypt: this game has another map, not changed");return null;}
            tell("D9_crypt: a missing ruby key is at its gate");return s.substring(0,at)+extra+s.substring(at);
        }catch(RuntimeException noGameYet){return null;}
    }
    /** In the backpack, or put away in a vault or a bag. */
    private static boolean owned(net.fdgames.GameWorld.GameData d,int item){
        if(d.backpack.c(item)>0||d.lostBackpack!=null&&d.lostBackpack.c(item)>0)return true;
        try{
            Field f=d.getClass().getDeclaredField("worldContainers");f.setAccessible(true);
            if(f.get(d)!=null)for(Object c:(List<?>)f.get(d))for(Field i:c.getClass().getDeclaredFields())if(i.getType()==net.fdgames.GameEntities.Helpers.Items.class){
                i.setAccessible(true);var items=(net.fdgames.GameEntities.Helpers.Items)i.get(c);if(items!=null&&items.c(item)>0)return true;
            }
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
        return false;
    }
    private static String corpse(int gate,int key,int x,int y){
        return "<object id=\""+(9000+gate)+"\" name=\"corpse\" type=\"container\" gid=\"485\" x=\""+x+"\" y=\""+y+"\" width=\"64\" height=\"64\"><properties><property name=\"icon\" value=\"corpse1\"/><property name=\"items\" value=\""+key
            +"\"/><property name=\"name\" value=\"@CORPSE\"/><property name=\"unique_tag\" value=\""+fresh("ruby_key_"+gate)+"\"/></properties></object>\n  ";
    }
    /** Secret doors on the only way through a quest, or to a thing that exists only once. With little Awareness the chance to notice them is zero. */
    private static final java.util.Set<String> NEEDED=java.util.Set.of("IM_sewer_2","IM_underlevel_1","F6_door_1","F6_door_2",
        "D11_abbey_1", // the way to the demon in The Cursed Abbey
        "I9_castle_1", // the only way on in Call of the Blood, from a castle nobody can leave before the end
        "ark_1_1","ark_2_2","ark_2_3", // the Ark: the red key card, the password and the Control Module, Amarisa's cell
        "D11_abbey_3","H6_bank_1","D9_crypt_4","G13_tomb_1","G13_tomb_2","G13_tomb_3", // ruby keys; the last three also lead to the heart in Lady of the Night
        "H7_temple_2", // the lever in The Dead God
        "G10_tomb_library", // the book it begins with
        "FT_library_1","FT_library_2", // both on the way in Lost in a Good Book
        "J12_door_1", // Hidalix in Cold Trail
        "C12_cave_1","D8_castle_6", // Path of the Deer, Ancient Verses
        "E10_maze_1","E10_maze_2","E10_maze_3","E10_maze_2_1","E10_maze_2_2", // the maze, and its second orb for The Lost Kingdom
        "H10_mine_2_a","H10_mine_2_b", // down to the City of the Ancients
        "D9_crypt_1","D9_crypt_3","E12_cave_2","F11_tomb_2","G7_tomb_1","G7_tomb_2","J9_cave_1","ng_sewers_1", // things that exist once: quill, toy, idol, codex, book, penny
        "H3_cave_1","H3_cave_2","H3_cave_3","H3_cave_4","H3_cave_5","H3_cave_6","H3_cave_7","H3_cave_8","H3_cave_9"); // levers of The Lost Kingdom, the wrong ones too
    private static final int NEAR=320,ENOUGH=30;
    /** Who was missing when the player came back: area, tag, the quest and its steps from and to, and where the player has to be. */
    private static final String[][] PEOPLE={
        // a place visited less than nine minutes ago is remembered without new people
        {"E9_cave","madman_sargos","web_terror","30","49"},{"NG","madman_sargos","web_terror","10","29"},
        // only ever placed by a talk: gone for good once the player fled from the fight
        {"FT","erhar_hostile","honor_among_thieves","52","52"},{"IM","night_lord","lady_night","90","90","351","1577"},{"G9","postman","dont_shoot_messenger","50","50"},
        // the Ark on the side of the Forsaken: who had looked around shortly before found nobody there
        {"I3_ark2","magister3","ark_lothasan","87","87"},{"I3_ark3","amarisa_reactor","where_is_amarisa","90","95"}};
    private static float clock,searched,outside,absent,silent,lying;private static String searching="";private static String anger="";private static Field tag;
    /** Every frame: whoever spends half a minute close to such a door finds it in the end. The game's own chances stay as they are. */
    static void frame(boolean playing){
        if(!playing)return;
        try{
            var d=net.fdgames.GameWorld.GameData.a();float now=d.e(),passed=now-clock;
            if(passed>=0&&passed<1)return;
            clock=now;if(passed<0||passed>3){seenIn="";friendly.clear();return;} // another save, or the time jumped
            leftBehind(d);
            // Companions told to wait outside came back at one door only. Scenes without them are all indoors, and only regions have names without "_".
            if(d.party.h()&&d.party.k().isEmpty()&&!d.CurrentLevel.contains("_")){
                if((outside+=passed)>=5){outside=0;d.party.i();net.fdgames.GameLevel.GameLevelData.s();tell("companions are back in "+d.CurrentLevel);}
            }else outside=0;
            if(!anger.isEmpty()&&net.fdgames.GameLevel.GameLevel.a(anger)!=null){new net.fdgames.GameLogic.ActionsSet("NPCHostile#"+anger).a();anger="";} // a second after he was placed: before that it has no effect
            // A companion sent home while down stayed down there for ever, and nobody can be talked to like that.
            boolean down=false;
            for(var n:net.fdgames.GameLevel.GameLevelData.g())if(n.as()&&d.party.d(n.spawn_id)!=null&&!n.spawn_id.equals(d.party.k())&&!d.party.h()){
                down=true;if((lying+=passed)>=5){lying=0;n.a("RECOVER",n.aj(),0.1f);tell(n.spawn_id+" is on their feet again at home");}
                break;
            }
            if(!down)lying=0;
            boolean gone=false;
            for(String[] w:PEOPLE){
                if(!d.CurrentLevel.equals(w[0]))continue;
                int at=is(w[2]);if(at<Integer.parseInt(w[3])||at>Integer.parseInt(w[4])||net.fdgames.GameLevel.GameLevel.a(w[1])!=null||talking())continue;
                if(w.length>5&&Math.hypot(Integer.parseInt(w[5])-d.player.x,Integer.parseInt(w[6])-d.player.y)>400)continue;
                gone=true;if((absent+=passed)>=3){absent=0;new net.fdgames.GameLogic.ActionsSet("NPCSpawn#"+w[1]).a();if(w[1].equals("night_lord"))new net.fdgames.GameLogic.ActionsSet("ItemDeactivate#barrier_statue").a();anger=w[1].equals("postman")||w[1].equals("amarisa_reactor")&&at==95?w[1]:"";tell(w[1]+" is in "+w[0]);}
                break;
            }
            if(!gone)absent=0;
            if(d.CurrentLevel.equals("E9_cave")||d.CurrentLevel.equals("E10_maze_2")||d.CurrentLevel.equals("FT_seventh")||d.CurrentLevel.equals("H6_manor")||d.CurrentLevel.equals("I3_ark3"))repair();
            // The Magister asks only once: a debate that broke off could neither be finished nor left.
            if(d.CurrentLevel.equals("I3_ark2")&&is("ark_lothasan")==72){
                var magister=net.fdgames.GameLevel.GameLevel.a("magister");net.fdgames.UI.P.a();
                if(magister==null||magister.as()||magister.aa().startsWith("[RED]")||net.fdgames.UI.P.q().isVisible())silent=0;
                else if((silent+=passed)>=3){silent=0;d.gameVariables.b("ark_lothasan",71);tell("the debate in the Ark can begin again");}
            }else silent=0;
            if(d.CurrentLevel.equals("I3_ark2"))lastSteps(is("ark_lothasan"),passed);else broken=0;
            if(d.CurrentLevel.equals("E10_tower"))tremadan();
            if(d.CurrentLevel.equals("I9_temple"))baron(is("invitation"),passed);else missing=0;
            waiting(d,passed);
            unspoken(d,passed);
            sold(d,passed);
            mourned(d);
            for(var door:net.fdgames.GameLevel.GameLevelData.z()){
                if(!"UNDETECTED".equals(String.valueOf((Object)door.c())))continue;
                if(tag==null){tag=door.getClass().getDeclaredField("secretdoor_tag");tag.setAccessible(true);}
                String name=String.valueOf(tag.get(door));
                if(!NEEDED.contains(name)||Math.hypot(door.x-d.player.x,door.y-d.player.y)>NEAR)continue;
                if(!searching.equals(name)){searching=name;searched=0;}
                searched+=passed;
                if(searched>=ENOUGH){searched=0;door.a(d.player.o(),100);tell("secret door "+name+" found after searching");}
                return;
            }
        }catch(RuntimeException noGameYet){}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
    private static String seenIn="";private static final Map<Integer,Integer> seen=new HashMap<>();
    /** Things quests need that the game itself does not count as quest things: a mace, a ring, a head, a key, a book and the medallions for the temple. */
    private static final Set<Integer> ALSO=Set.of(586,2502,2503,2505,2605,2636);
    /** A quest thing left on the ground or in an opened chest was gone for good once the area was set up again. It now lies where it was left.
     *  What lies in the area is kept in the save, one number for each thing: where it was, or 0 when it was taken. */
    private static void leftBehind(net.fdgames.GameWorld.GameData d){
        Map<Integer,Integer> here=new HashMap<>();Set<Integer> around=new HashSet<>();
        for(var l:net.fdgames.GameLevel.GameLevelData.e())if(!l.destroy)for(int i:l.d().e())if(quest(i)){here.put(i,place(l.x,l.y));around.add(i);}
        for(var c:net.fdgames.GameLevel.GameLevelData.h())for(int i:c.items.e())if(quest(i)){
            around.add(i);String t=container(c);if(t!=null&&!t.isEmpty()&&d.b(t))here.putIfAbsent(i,place(c.x,c.y));
        }
        String area=d.CurrentLevel,name="JEK_left_"+area+"_";
        if(!seenIn.equals(area)){
            seenIn=area;seen.clear();
            // first look at this area: what was left here and is nowhere now went with the old area
            for(String v:variables(d.gameVariables,name,"[0-9]+")){
                int at=is(v),item=Integer.parseInt(v.substring(name.length()));
                if(at<=0||around.contains(item))continue;
                if(owned(d,item)||(item==2600||item==2601)&&is("shards_fate")>21){d.gameVariables.b(v,0);continue;}
                net.fdgames.GameLevel.GameLevel.a(at>>13,at&8191,item);here.put(item,at);tell("item "+item+" still lies in "+area);
            }
        }
        for(var e:here.entrySet())if(is(name+e.getKey())!=e.getValue())d.gameVariables.b(name+e.getKey(),e.getValue());
        for(int i:seen.keySet())if(!here.containsKey(i)&&is(name+i)>0)d.gameVariables.b(name+i,0);
        seen.clear();seen.putAll(here);
    }
    private static boolean quest(int item){return item!=0&&(ALSO.contains(item)||net.fdgames.Rules.Rules.o(item));}
    private static int place(int x,int y){return Math.max(x,0)<<13|Math.min(Math.max(y,1),8191);}
    private static Field containerTag,all,variable;
    private static String container(net.fdgames.GameEntities.Final.MapContainer c){
        try{
            if(containerTag==null){containerTag=c.getClass().getDeclaredField("container_tag");containerTag.setAccessible(true);}
            return (String)containerTag.get(c);
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
    private static List<String> variables(net.fdgames.GameWorld.GameVariables v,String start,String rest){
        try{
            if(all==null){all=v.getClass().getDeclaredField("variables");all.setAccessible(true);}
            List<String> names=new ArrayList<>();
            for(Object o:(List<?>)all.get(v)){
                if(variable==null){variable=o.getClass().getDeclaredField("name");variable.setAccessible(true);}
                String n=(String)variable.get(o);if(n!=null&&n.startsWith(start)&&n.substring(start.length()).matches(rest))names.add(n);
            }
            return names;
        }catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
    private static boolean talking(){net.fdgames.UI.P.a();return net.fdgames.UI.P.q().isVisible();}
    private static boolean here(String tag){var n=net.fdgames.GameLevel.GameLevel.a(tag);return n!=null&&!n.as();}
    private static float broken,missing,waited,without;
    /** People a quest needs who exist once. Killed by a wandering monster they stayed dead, and the quest could never be finished.
     *  Not in this list: those whose death is part of a quest. */
    private static final Set<String> GIVERS=Set.of("C11_three_claws","C11_laughing_deer","D11_captain","E10_mino_hpriest","E10_mino_king","FT_library_guardian","janod",
        "goblin_weaponsmith","IM_torden","cordelia","J9_princess","K11_captain");
    private static final Map<String,Boolean> friendly=new HashMap<>();
    /** Whoever was no enemy of the player a second before comes back when the area is set up again. Those the player fought stay dead. */
    private static void mourned(net.fdgames.GameWorld.GameData d){
        for(var n:net.fdgames.GameLevel.GameLevelData.g())if(n.unique_tag!=null&&GIVERS.contains(n.unique_tag)&&!n.as())friendly.put(n.unique_tag,!n.aa().startsWith("[RED]"));
        for(String t:GIVERS)if(Boolean.TRUE.equals(friendly.get(t))&&d.i(t)){friendly.remove(t);while(d.i(t))d.g(t);tell(t+" was no enemy and will be back");}
    }
    /** Two things a quest asks for can be sold like any other: quest, its step with the thing, the thing, its step without. */
    private static final String[][] SOLD={{"warrior_honor","20","2502","10"},{"initiates_end","20","586","10"}};
    /** Without the thing nobody could finish the quest: it goes back to the search, and the thing is where it was found. */
    private static void sold(net.fdgames.GameWorld.GameData d,float passed){
        for(String[] w:SOLD){
            int item=Integer.parseInt(w[2]);
            if(is(w[0])!=Integer.parseInt(w[1])||worn(d,item)||owned(d,item)||lies(d,item))continue;
            if((without+=passed)>=3){without=0;d.gameVariables.b(w[0],Integer.parseInt(w[3]));tell(w[0]+" goes back to the search for "+item);}
            return;
        }
        without=0;
    }
    /** Scenes that raise the quest first and then open a talk which is the only way on. When the talk did not open, it never came again. Every end of these talks moves the quest or ends the speaker's part. */
    private static final String[][] SCENES={
        {"J10","world_stage","10","cordelia","J10_play"},{"C13_pits","ancient_seal","40","hirge","C13_seal"},{"E10_tower","key_to_past","25","trix","E10_tower_trix"},
        {"F10_cave","wild_mystery","90","druid_rhoneis","F10_druid"},{"F6_temple","temple_sleepers","80","azeran","F6_azeran"},{"I3_ark","ark_lothasan","85","valeran","I3_ark_valeran","1616","1152"},
        {"I3_ark2","where_is_amarisa","70","I3_amarisa","I3_ark_amarisa_cell","1719","1927"},{"NG_sewers","mad_wizard","40","human_werewolf","NG_sewers_werewolf"},{"NG_sewers","want_letter_back","90","adaon","adaon_leaves"}};
    private static float unsaid;
    private static void unspoken(net.fdgames.GameWorld.GameData d,float passed){
        for(String[] w:SCENES){
            if(!d.CurrentLevel.equals(w[0])||is(w[1])!=Integer.parseInt(w[2])||talking())continue;
            var who=net.fdgames.GameLevel.GameLevel.a(w[3]);
            if(who==null&&w.length>5&&Math.hypot(Integer.parseInt(w[5])-d.player.x,Integer.parseInt(w[6])-d.player.y)<400){
                if((unsaid+=passed)>=3){unsaid=0;new net.fdgames.GameLogic.ActionsSet("NPCSpawn#"+w[3]).a();tell(w[3]+" is there again");} // placed for the step before only
                return;
            }
            if(who==null||who.as()||who.aa().startsWith("[RED]")||Math.hypot(who.x-d.player.x,who.y-d.player.y)>500)continue;
            if((unsaid+=passed)>=4){unsaid=0;new net.fdgames.GameLogic.ActionsSet("StartConversation#"+w[3]+","+w[4]).a();tell("the talk with "+w[3]+" opens again");}
            return;
        }
        unsaid=0;
    }
    private static boolean around(int item){
        for(var l:net.fdgames.GameLevel.GameLevelData.e())if(!l.destroy)for(int i:l.d().e())if(i==item)return true;
        for(var c:net.fdgames.GameLevel.GameLevelData.h())for(int i:c.items.e())if(i==item)return true;
        return false;
    }
    private static boolean worn(net.fdgames.GameWorld.GameData d,int item){
        if(d.player.sheet.e(item)>0)return true;
        for(var n:d.party.companions)if(n.sheet!=null&&n.sheet.e(item)>0)return true;
        return false;
    }
    private static boolean lies(net.fdgames.GameWorld.GameData d,int item){
        for(String v:variables(d.gameVariables,"JEK_left_",".+_"+item))if(is(v)>0)return true;
        return false;
    }
    /** Steps that wait for somebody who was only ever placed by a talk and is gone now, or who died a step too early. */
    private static void waiting(net.fdgames.GameWorld.GameData d,float passed){
        String did=null,what="";
        switch(d.CurrentLevel){
            case "NI"->{ // The Collectionist: the monster from the three idols was gone for good once the player left the town
                int at=is("collectionist");
                if(at>=13&&at<90&&net.fdgames.GameLevel.GameLevel.a("nightwalker")==null&&Math.hypot(711-d.player.x,885-d.player.y)<300){did="NPCSpawn#nightwalker";what="the monster of the idols is back";}
            }
            case "I12"->{ // Lost in a Good Book: whoever fled from the giants found Sulidar on the ground again, and he does not speak. Not before both are dead: they would kill him
                if(is("lost_good_book")==50&&d.i("I12_glunk")&&d.i("I12_brogg")&&net.fdgames.GameLevel.GameLevel.a("free_sulidar")==null){did="NPCSpawn#free_sulidar;NPCDespawn#sulidar";what="Sulidar can be talked to";}
            }
            case "I12_cave"->{ // whoever had looked into the cave shortly before the deal with the giants never found their food there
                if(is("lost_good_book")==43&&!owned(d,2610)&&!lies(d,2610)&&!around(2610)){
                    for(var c:net.fdgames.GameLevel.GameLevelData.h())if(Math.hypot(c.x-343,c.y-1293)<64){c.items.a(2610);tell("the giants' food is in the barrel");break;}}
            }
            case "FT_library"->{ // the gates stayed shut for whoever had been here shortly before the quest
                if(is("lost_good_book")>=10)for(var m:net.fdgames.GameLevel.GameLevelData.j())if("grate1".equals(m.tag)&&m.e()){did="ItemHide#grate1;ItemWalkable#grate1";what="the gates in the library are open";break;}
            }
            case "G10_cave"->{ // The Prodigal Daughter: the weakened Undermother was not there any more after a flight
                if(is("prodigal_daughter")==90&&!d.i("undermother")&&net.fdgames.GameLevel.GameLevel.a("undermother_weak")==null){
                    did="NPCDespawn#undermother;NPCSpawn#undermother_weak"+(is("zuzsare_assist")==1?";NPCSpawn#zuzsare_um":"");what="the weakened Undermother is back";}
                else if(is("prodigal_daughter")>=10&&is("prodigal_daughter")<80&&d.i("zuzsare")){did="SetVariable#prodigal_daughter,80";what="Zuz'sare was dead already";}
                else if(is("prodigal_daughter")>=10&&is("prodigal_daughter")<100&&d.i("undermother")){did="SetVariable#prodigal_daughter,110";what="the Undermother was dead already";}
                else if(is("prodigal_daughter")!=90&&is("prodigal_daughter")<110&&d.i("undermother")&&is("um_unweakened")!=1){did="SetVariable#um_unweakened,1";what="the Undermother died at full strength";}
            }
            case "D12"->{ // Defending the Outpost: only Xerla could begin the night of the attack
                int at=is("outpost_defense");
                if(at>=10&&at<45&&d.i("D12_xerla")){did="SetVariable#outpost_defense,45;NPCSpawn#attack";what="the outpost is attacked without Xerla";}
            }
            case "J10_island"->{ // The World is a Stage: the Manticore only counted when it died after the talk with Laertes
                if(is("world_stage")==60&&d.i("J10_manticore")){did="SetVariable#world_stage,70;StartConversation#laertes,J10_island_laertes";what="the Manticore was dead already";}
            }
            case "J9"->{ // The Princess of the Sea: her true shape only came right after her last word
                if(is("princess_sea")==90&&!here("elleira")&&!here("batrax_elleira")&&Math.hypot(2588-d.player.x,744-d.player.y)<300){did="NPCSpawn#batrax_elleira";what="Elleira's true shape is there";}
            }
            default->{}
        }
        if(did==null||talking()){waited=0;return;}
        if((waited+=passed)<3)return;
        waited=0;new net.fdgames.GameLogic.ActionsSet(did).a();tell(what);
    }
    /** Call of the Blood: only the Baron's death opens Eirenda's cage. Dead a step too early, gone, or still waiting for the end of a talk, he kept it shut for ever. */
    private static void baron(int at,float passed){
        var baron=net.fdgames.GameLevel.GameLevel.a("baron");
        if(at<85||at>=90||talking()||baron!=null&&!baron.as()&&baron.aa().startsWith("[RED]")){missing=0;return;}
        if((missing+=passed)<3)return;
        missing=0;var d=net.fdgames.GameWorld.GameData.a();String did;
        if(baron!=null&&!baron.as()){did="NPCHostile#baron;NPCHostile#lord";tell("the Baron fights after all");}
        else if(d.i("I9_temple_baron")){did="SetVariable#invitation,90;ItemHide#grate1;ItemWalkable#grate1";tell("the Baron is dead, Eirenda's cage is open");}
        else{did="NPCSpawn#baron";tell("the Baron is back");}
        new net.fdgames.GameLogic.ActionsSet(did).a();
    }
    /** The end of the debate in the Ark: if the game was closed in between, the Magister stood there without a word and the main computer could not be used. */
    private static void lastSteps(int ark,float passed){
        boolean magister=here("magister")||here("magister2"),stuck=ark==76?!here("magister2"):ark==77?magister&&!here("horror"):ark==80&&magister;
        if(!stuck||talking()){broken=0;return;}
        if((broken+=passed)<3)return;
        broken=0;String gate=";ItemDeactivate#gate_barrier;ItemWalkable#gate_barrier",leave="NPCDespawn#forsaken;NPCDespawn#forsaken_1;NPCDespawn#magister;NPCDespawn#magister2";
        new net.fdgames.GameLogic.ActionsSet(ark==76?"NPCDespawn#magister;NPCSpawn#magister2"+gate:ark==77?leave+";NPCSpawn#horror"+gate:leave+";NPCDespawn#valeran;NPCDespawn#calenda").a();
        tell("the end in the Ark goes on from "+ark);
    }
    /** Tremadan's image was only there once the tower had been left for a while: after the twelfth shard nobody seemed to come. */
    private static void tremadan(){
        int shards=is("shards_fate"),ark=is("ark_lothasan");
        var d=net.fdgames.GameWorld.GameData.a();if(d.lostBackpack==null)d.lostBackpack=new net.fdgames.GameEntities.Helpers.Items(); // the twelfth shard looks into it
        if(shards>=10&&!talking()&&image("tremadan2"))new net.fdgames.GameLogic.ActionsSet("NPCDespawn#tremadan2").a(); // hearing him again would take the shards back out
        if(shards>=14&&shards<100)image("tremadan3","E10_tremadan_3",83,377);
        else if(ark>=15&&ark<20)image("tremadan4","E10_tremadan_4",136,1626);
    }
    private static boolean image(String tag){
        for(var n:net.fdgames.GameLevel.GameLevel.l())if(tag.equals(n.tag))return true;
        return false;
    }
    private static void image(String tag,String talk,int x,int y){
        if(image(tag))return;
        net.fdgames.GameLevel.GameLevel.l().add(new net.fdgames.GameEntities.Final.StaticNPC(x,y,"r","tremadan",talk,38,"",net.fdgames.Helpers.GameString.a("TREMADAN_IMAGE",true),null,tag,new net.fdgames.GameLogic.ConditionsSet()));
        tell(tag+" is in the tower");
    }
    /** Saves that are locked already, as soon as they are loaded. */
    static void repair(){
        try{
            if(is("fair_deal")==110&&is("mad_wizard")!=200){net.fdgames.GameWorld.GameData.a().gameVariables.b("fair_deal",10);tell("A Fair Deal is open again");}
            // Older versions of the game went to the end of the golem's quest when the Lifestone was found too early; he then never spoke of the temple.
            int golem=is("trader_golem");
            if(golem>=50&&is("temple_sleepers")<10){
                var v=net.fdgames.GameWorld.GameData.a().gameVariables;
                if(golem<100)v.b("trader_golem",40);else v.b("temple_sleepers",10); // he already has the stone: the library is next
                tell("the trader golem tells about the temple again, was at "+golem);
            }
            // Lady Xidar is dead but the quest was thrown back: it can go on with the centurion, and the way out is open.
            var all=net.fdgames.GameWorld.GameData.a();
            if(all.i("xidar")&&is("web_terror")<90){
                all.gameVariables.b("web_terror",90);tell("A Web of Terror is won again");
                if(all.CurrentLevel.equals("E9_cave"))new net.fdgames.GameLogic.ActionsSet("ItemHide#barrier1;ItemWalkable#barrier1;ItemHide#barrier2;ItemWalkable#barrier2").a();
            }
            // The Snake is dead, and the Chancellor who wanted her necklace too.
            if(is("snake_gang")==90&&all.i("H6_chancellor")){all.gameVariables.b("snake_gang",120);tell("The Snake Gang ended without the Chancellor");}
            // Valeran had gone before he could speak of Amarisa: she never went to the reactor then.
            if(is("ark_lothasan")==85&&is("where_is_amarisa")<90&&all.CurrentLevel.equals("I3_ark3")){all.gameVariables.b("where_is_amarisa",90);tell("Amarisa is at the reactor");}
            // Rolf and then Nifuruc died: the quest waits for a report to Rolf, and nobody is left to end it. The key is at its gate then.
            int thieves=is("honor_among_thieves");
            if((thieves==80||thieves==90)&&all.i("erhar")&&all.CurrentLevel.equals("FT_seventh")&&net.fdgames.GameLevel.GameLevelData.g().stream().noneMatch(n->"erhar".equals(n.spawn_id))){all.gameVariables.b("honor_among_thieves",110);tell("Honor among Thieves ended without Rolf");}
            if(all.i("E10_mino_king")&&is("lost_kingdom")>0&&is("lost_kingdom")<100){all.gameVariables.b("lost_kingdom",110);tell("The Lost Kingdom ended with its king");}
            // Adaon only goes home to New Garand after his talk in the sewers; freed but without that talk he was gone for good once sent away.
            var g=net.fdgames.GameWorld.GameData.a();
            if(is("want_letter_back")>=70&&is("adaon_free")<1&&g.party.c("adaon")&&!g.CurrentLevel.equals("NG_dungeon")&&!g.CurrentLevel.equals("NG_sewers")){
                g.gameVariables.b("adaon_free",1);tell("Adaon can be found in New Garand from now on");
            }
        }catch(RuntimeException noGameYet){}
    }
    private static Object get(x w,String f){try{Field v=x.class.getDeclaredField(f);v.setAccessible(true);return v.get(w);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}}
    /** Before a line is shown: a place in the talk where nobody has anything to say ends it, the game would stop with an error. */
    public static int next(x w,int line){
        if(line==1)repair();
        if(line!=0&&((net.fdgames.GameLogic.Conversation)get(w,"b")).a(line)==null){tell("talk without a line at "+line+", ended");return 0;}
        return line;
    }
    /** After a line is shown: without any answer to pick the player could not leave, so there is always one. */
    public static void shown(x w){
        if(!w.isVisible())return;
        for(String f:new String[]{"j","k","l","m"})if(((com.badlogic.gdx.scenes.scene2d.Actor)get(w,f)).isVisible())return;
        tell("talk without an answer, leave added");
        var first=(net.fdgames.UI.E)get(w,"j");first.setVisible(true);first.setText("[BLUE]1. ("+net.fdgames.Helpers.GameString.a("LEAVE")+")[]");
        try{Field d=x.class.getDeclaredField("d");d.setAccessible(true);d.setInt(w,0);}catch(ReflectiveOperationException e){throw new IllegalStateException(e);}
    }
}
