import java.io.*;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.nio.file.*;
import java.util.*;
import net.fdgames.GameEntities.Final.*;
import net.fdgames.GameLevel.GameLevelData;
import net.fdgames.GameWorld.GameData;
import net.fdgames.Rules.Rules;

/**
 * Optional gameplay assistance, off at every start. It works on the running game's own state; the user's
 * game archive is never changed.
 */
public final class JekCheats {
    static final int INVINCIBLE=0,MANA=1,GOLD=2,RECHARGE=3,RECOVERY=4,XP=5,LOOT=6,SPEED=7;
    static final String[] LABELS={"Invincibility","Unlimited Mana","Unlimited Gold","Instant Skill Recharge","Infinite Recovery Uses","Experience","Loot Drops","Movement Speed"};
    private static final int[] STEPS={1,2,5,10},HALVES={2,3,4}; // walking speed counts in halves: x1, x1.5, x2
    private static int[] steps(int i){return i==SPEED?HALVES:STEPS;}
    private static final int GOLD_FLOOR=999_999;
    private static final int[] value={0,0,0,0,0,1,1,2};
    private static Field gold,npcTable,npcDropped,lootGold;
    private static Player player;
    private static int failures;
    private static final Map<NPC,Boolean> living=new WeakHashMap<>();
    private static final Map<MapContainer,Boolean> seen=new WeakHashMap<>();

    /** Called from the guard placed at the start of the hero's damage method. */
    public static boolean immune(){return value[INVINCIBLE]!=0;}

    private static boolean awarding;
    /** Called from the guard at the start of the hero's experience method: one larger award in place of the game's own. */
    public static boolean gain(Player p,int xp){
        int times=value[XP];
        if(times<=1||xp<=0||awarding)return false;
        // What the hero receives, after party share and bonuses rounded up, is to be exactly the multiple.
        boolean party=GameData.a().party.b();
        int goal=times*received(p,xp,party),ask=xp*times;
        while(ask>xp&&received(p,ask-1,party)>=goal)ask--;
        while(received(p,ask,party)<goal)ask++;
        awarding=true;
        try{p.j(ask);}finally{awarding=false;}
        return true;
    }
    private static int received(Player p,int xp,boolean party){return p.sheet.l(party?(int)(xp*0.8f):xp);}

    /** Must run before anything loads these classes. */
    static void installGuards(){
        install("net.fdgames.GameEntities.Final.Player","net.fdgames.GameEntities.Final.Door","a","(Lnet/fdgames/GameEntities/Helpers/Damage;IZI)V","immune");
        install("net.fdgames.b.a","net.fdgames.b.d","a","(Ljava/lang/String;)V","reportHere");
        install("net.fdgames.Helpers.Serializer","net.fdgames.Helpers.GameString","b","(II)V","saving");
        installSprites();
    }
    /** Called from the guard at the start of saving: the speed is part of a save, and must stay the normal one there. */
    public static boolean saving(){
        var d=GameData.a();if(d!=null&&d.player!=null)d.player.speedModifier=1;
        return false; // the save goes on; the next frame sets the chosen speed again
    }
    private static void installSprites(){
        String name="com.badlogic.gdx.graphics.g2d.SpriteBatch",batch="(L"+name.replace('.','/')+";",hooks="com/badlogic/gdx/graphics/g2d/JekSprites",tex="Lcom/badlogic/gdx/graphics/Texture;";
        ClassLoader loader=JekCheats.class.getClassLoader();
        try(InputStream in=loader.getResourceAsStream(name.replace('.','/')+".class")){
            byte[] c=in.readAllBytes();
            c=guard(c,"setupMatrices","()V",hooks,"setup",batch+")Z",0x2a);
            c=guard(c,"switchTexture","("+tex+")V",hooks,"change",batch+tex+")Z",0x2a,0x2b);
            c=guard(c,"draw","("+tex+"[FII)V",hooks,"room",batch+"I)Z",0x2a,0x15,4);
            c=guard(c,"flush","()V",hooks,"send",batch+")Z",0x2a);
            MethodHandles.privateLookupIn(Class.forName(hooks.replace('/','.'),false,loader),MethodHandles.lookup()).defineClass(c);
            OriginalGameBootHost.log("sprite merging PASS");
        }catch(Throwable t){OriginalGameBootHost.log("sprite merging unavailable "+t);}
    }
    static void init(Path root)throws Exception{
        Files.deleteIfExists(root.resolve("ps5-cheats.properties")); // up to 068 the choices were kept; now every start has all of them off
        gold=field(Player.class,"gold");npcTable=field(NPC.class,"lootTable");npcDropped=field(NPC.class,"droppedloot");lootGold=field(Loot.class,"gold");
    }
    /** Defines a guarded copy of one game class in memory, before the game first uses it. */
    private static void install(String name,String neighbour,String method,String descriptor,String check){
        ClassLoader loader=JekCheats.class.getClassLoader();
        try(InputStream in=loader.getResourceAsStream(name.replace('.','/')+".class")){
            byte[] guarded=guard(in.readAllBytes(),method,descriptor,"JekCheats",check,"()Z");
            if(check.equals("immune"))guarded=guard(guarded,"j","(I)V","JekCheats","gain","(L"+name.replace('.','/')+";I)Z",0x2a,0x1b);
            MethodHandles.privateLookupIn(Class.forName(neighbour,false,loader),MethodHandles.lookup()).defineClass(guarded);
            OriginalGameBootHost.log("guard "+check+" PASS");
        }catch(Throwable t){OriginalGameBootHost.log("guard "+check+" unavailable "+t);}
    }
    private static int reports;
    /** The game's error reporter sends its messages online with a device id. Note the place here instead. */
    public static boolean reportHere(){
        if(reports++<40)OriginalGameBootHost.log("game reported an error at "+StackWalker.getInstance().walk(f->f.skip(2).limit(3).map(Object::toString).toList()));
        return true;
    }
    static Properties load(Path f){
        Properties p=new Properties();
        if(Files.isRegularFile(f))try(InputStream in=Files.newInputStream(f)){p.load(in);}catch(IOException|IllegalArgumentException e){OriginalGameBootHost.log("cannot read "+f.getFileName()+" "+e);}
        return p;
    }
    static void store(Path f,Properties p){
        Path t=f.resolveSibling(f.getFileName()+".tmp");
        try{try(OutputStream o=Files.newOutputStream(t)){p.store(o,null);}Files.move(t,f,StandardCopyOption.REPLACE_EXISTING);}
        catch(IOException e){OriginalGameBootHost.log("cannot write "+f.getFileName()+" "+e);}
    }
    private static Field field(Class<?> c,String n)throws Exception{Field f=c.getDeclaredField(n);f.setAccessible(true);return f;}

    static String text(int i){return LABELS[i]+":  "+(i<XP?(value[i]==0?"Off":"On"):i==SPEED?new String[]{"x1","x1.5","x2"}[value[i]-2]:"x"+value[i]);}
    static void next(int i){
        if(i<XP)value[i]^=1;
        else{int[] s=steps(i);int k=0;while(s[k]!=value[i])k++;value[i]=s[(k+1)%s.length];}
        OriginalGameBootHost.log("cheat "+text(i));
    }

    /** Runs before each frame of the game. */
    static void frame(boolean gameplay){
        if(!gameplay){player=null;living.clear();return;}
        try{apply();}catch(Throwable t){if(failures++<10)OriginalGameBootHost.log("cheats "+t);}
    }
    private static void apply()throws Exception{
        Player p=GameData.a().player;
        if(p==null||p.sheet==null){player=null;return;}
        var stats=p.sheet.stats;
        if(value[INVINCIBLE]!=0)stats.missingHP=0;
        if(value[MANA]!=0)stats.missingMana=0;
        if(value[GOLD]!=0&&gold.getInt(p)<GOLD_FLOOR)gold.setInt(p,GOLD_FLOOR);
        if(value[RECHARGE]!=0)p.sheet.skillSet.e();
        if(value[RECOVERY]!=0)p.usedRecover=0;
        p.speedModifier=value[SPEED]/2f; // the game itself always leaves the hero at 1

        loot();
    }
    private static void loot()throws Exception{
        int extra=value[LOOT]-1;
        for(NPC n:new ArrayList<>(living.keySet()))if(npcDropped.getBoolean(n)){
            living.remove(n);
            ArrayList<Integer> items=new ArrayList<>();int coins=0;
            for(int i=0;i<extra;i++)for(String table:((String)npcTable.get(n)).split(";")){items.addAll(roll(table));coins+=Rules.d(table);}
            if(items.isEmpty()&&coins<=0)continue;
            // All of it goes into the bag the game dropped, as one sum of gold, not into more bags beside it.
            for(Loot bag:GameLevelData.e())if(!bag.destroy&&bag.x==n.x+32&&bag.y==n.y+32){
                lootGold.setInt(bag,bag.e()+coins);coins=0;
                items.removeIf(id->bag.d().a(id)); // what does not fit stays for a second bag
                break;
            }
            while(!items.isEmpty()||coins>0){
                var part=new ArrayList<>(items.subList(0,Math.min(20,items.size())));items.subList(0,part.size()).clear();
                net.fdgames.GameLevel.GameLevel.a(n.x+32,n.y+32,part,coins);coins=0;
            }
        }
        for(NPC n:GameLevelData.g())if(!npcDropped.getBoolean(n))living.put(n,true);
        for(MapContainer c:GameLevelData.h())if(seen.put(c,true)==null&&extra>0&&c.loot_table!=null&&!c.loot_table.isEmpty())
            for(int i=0;i<extra;i++)for(String table:c.loot_table.split(",")){
                for(int id:roll(table))c.items.a(id);
                c.gold+=Rules.d(table);
            }
    }
    /** One more roll of the game's table, leaving out items that drive quests. */
    private static ArrayList<Integer> roll(String table){
        ArrayList<Integer> r=Rules.e(table);
        r.removeIf(id->{var item=Rules.c(id);return item==null||item.OnTake!=null&&item.OnTake.actions!=null&&!item.OnTake.actions.isEmpty();});
        return r;
    }

    /** Returns the class with "if(JekCheats.check())return;" placed at the start of one void method. */
    static byte[] guard(byte[] in,String method,String descriptor,String owner,String check,String checkType,int... load)throws IOException{
        DataInputStream d=new DataInputStream(new ByteArrayInputStream(in));
        ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream o=new DataOutputStream(b);
        o.writeLong(d.readLong());
        int n=d.readUnsignedShort();o.writeShort(n+7);
        String[] utf=new String[n];
        for(int i=1;i<n;i++){
            int tag=d.readUnsignedByte();o.writeByte(tag);
            switch(tag){
                case 1->{utf[i]=d.readUTF();o.writeUTF(utf[i]);}
                case 3,4,9,10,11,12,17,18->o.writeInt(d.readInt());
                case 5,6->{o.writeLong(d.readLong());i++;}
                case 7,8,16,19,20->o.writeShort(d.readUnsignedShort());
                case 15->{o.writeByte(d.readByte());o.writeShort(d.readShort());}
                default->throw new IOException("constant "+tag);
            }
        }
        o.writeByte(1);o.writeUTF(owner);o.writeByte(7);o.writeShort(n);
        o.writeByte(1);o.writeUTF(check);o.writeByte(1);o.writeUTF(checkType);
        o.writeByte(12);o.writeShort(n+2);o.writeShort(n+3);
        o.writeByte(10);o.writeShort(n+1);o.writeShort(n+4);o.writeByte(1);o.writeUTF("StackMapTable");
        o.writeShort(d.readShort());o.writeInt(d.readInt());
        int k=d.readUnsignedShort();o.writeShort(k);for(int i=0;i<k;i++)o.writeShort(d.readShort());
        int done=0;
        for(int section=0;section<2;section++){
            int members=d.readUnsignedShort();o.writeShort(members);
            for(int m=0;m<members;m++){
                o.writeShort(d.readShort());int called=d.readUnsignedShort();o.writeShort(called);int type=d.readUnsignedShort();o.writeShort(type);
                int attributes=d.readUnsignedShort();o.writeShort(attributes);
                for(int a=0;a<attributes;a++){
                    int name=d.readUnsignedShort();byte[] body=new byte[d.readInt()];d.readFully(body);
                    if(section==1&&method.equals(utf[called])&&descriptor.equals(utf[type])&&"Code".equals(utf[name])){body=guardCode(body,utf,n+5,load);done++;}
                    o.writeShort(name);o.writeInt(body.length);o.write(body);
                }
            }
        }
        d.transferTo(o);
        if(done!=1)throw new IOException("method count "+done);
        return b.toByteArray();
    }
    private static byte[] guardCode(byte[] in,String[] utf,int method,int[] load)throws IOException{
        DataInputStream d=new DataInputStream(new ByteArrayInputStream(in));
        ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream o=new DataOutputStream(b);
        final int shift=7+load.length;o.writeShort(Math.max(2,d.readUnsignedShort()));o.writeShort(d.readShort());
        byte[] code=new byte[d.readInt()];d.readFully(code);
        o.writeInt(code.length+shift);
        for(int l:load)o.writeByte(l);
        o.writeByte(0xb8);o.writeShort(method);o.writeByte(0x99);o.writeShort(4);o.writeByte(0xb1);o.write(code);
        int handlers=d.readUnsignedShort();o.writeShort(handlers);
        for(int i=0;i<handlers;i++){for(int j=0;j<3;j++)o.writeShort(d.readUnsignedShort()+shift);o.writeShort(d.readShort());}
        int attributes=d.readUnsignedShort();boolean frames=false;
        ByteArrayOutputStream rest=new ByteArrayOutputStream();DataOutputStream out=new DataOutputStream(rest);
        for(int a=0;a<attributes;a++){
            int name=d.readUnsignedShort();byte[] body=new byte[d.readInt()];d.readFully(body);
            if("StackMapTable".equals(utf[name])){body=guardFrames(body,shift);frames=true;}
            out.writeShort(name);out.writeInt(body.length);out.write(body);
        }
        if(!frames){out.writeShort(method+1);out.writeInt(3);out.writeShort(1);out.writeByte(shift);attributes++;} // a method without branches had none
        o.writeShort(attributes);rest.writeTo(o);
        return b.toByteArray();
    }
    /** Adds the frame reached when the guard falls through; the next frame's distance is counted from it. */
    private static byte[] guardFrames(byte[] in,int shift)throws IOException{
        int count=(in[0]&255)<<8|in[1]&255,type=in[2]&255;byte[] r=in.clone();
        if(type<=127){if((type&63)==0)throw new IOException("frame at 0");r[2]--;}
        else{int at=(in[3]&255)<<8|in[4]&255;at--;r[3]=(byte)(at>>8);r[4]=(byte)at;}
        ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream o=new DataOutputStream(b);
        o.writeShort(count+1);o.writeByte(shift);o.write(r,2,r.length-2);
        return b.toByteArray();
    }
    private JekCheats(){}
}
