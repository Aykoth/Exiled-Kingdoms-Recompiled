import jdk.internal.org.objectweb.asm.*;import java.io.*;import java.nio.file.*;import java.util.*;
import static jdk.internal.org.objectweb.asm.Opcodes.*;
/** Adds the calls to JekSorrow to the player's own game classes. Every place must be found the expected number of times. */
public class JekSorrowPatch{
    static final String G="net/fdgames/",E=G+"GameEntities/",S=E+"CharacterSheet/",H=E+"Helpers/",J="JekSorrow";
    static Map<String,Integer> hits=new TreeMap<>();
    static void hit(String k){hits.merge(k,1,Integer::sum);}
    static class V extends MethodVisitor{V(MethodVisitor m){super(ASM8,m);}
        void call(String n,String d){super.visitMethodInsn(INVOKESTATIC,J,n,d,false);}
        void me(){super.visitVarInsn(ALOAD,0);}
        void field(String w,String f,String d){super.visitFieldInsn(GETFIELD,w,f,d);}}
    interface Hook{V on(MethodVisitor m,String name,String desc);}
    private static ClassLoader game;private static final Map<String,byte[]> done=new HashMap<>();
    static byte[] bytes(String cls)throws IOException{byte[] b=done.get(cls+".class");if(b!=null)return b;try(InputStream i=game.getResourceAsStream(cls+".class")){return i.readAllBytes();}}
    static void patch(String cls,int max,Hook h,String... fields)throws Exception{
        ClassReader r=new ClassReader(bytes(cls));ClassWriter w=new ClassWriter(r,ClassWriter.COMPUTE_MAXS);
        r.accept(new ClassVisitor(ASM8,w){
            public MethodVisitor visitMethod(int a,String n,String d,String s,String[] e){MethodVisitor m=super.visitMethod(a,n,d,s,e);V v=h.on(m,n,d);return v==null?m:v;}
            public void visitEnd(){for(String f:fields)super.visitField(ACC_PUBLIC,f,"Z",null,null).visitEnd();super.visitEnd();}},0);
        done.put(cls+".class",w.toByteArray());
    }
    /** For the build: writes the changed classes to a folder, to compile JekSorrow against. usage: GAME OUT_DIR */
    public static void main(String[] a)throws Exception{
        try(var l=new java.net.URLClassLoader(new java.net.URL[]{Path.of(a[0]).toUri().toURL()},null)){
            for(var e:apply(l).entrySet()){Path p=Path.of(a[1]).resolve(e.getKey());Files.createDirectories(p.getParent());Files.write(p,e.getValue());}
        }
    }
    public static Map<String,byte[]> apply(ClassLoader from)throws Exception{
        game=from;
        patch(G+"Rules/BonusSet",0,(m,n,d)->new V(m){public void visitIntInsn(int o,int v){if(v==150){v=250;hit("crit");}super.visitIntInsn(o,v);}});
        wrap(G+"Rules/Skill","b","()Ljava/lang/String;",(v,i)->{i.run();v.call("name","(Ljava/lang/String;)Ljava/lang/String;");});
        wrap(H+"SkillSet","d","()V",(v,i)->{i.run();v.me();v.call("bonus","(L"+H+"SkillSet;)V");});
        patch(G+"Helpers/FDUtils",0,(m,n,d)->!(n+d).equals("d(Ljava/lang/String;)Ljava/lang/String;")?null:new V(m){public void visitCode(){super.visitCode();hit("text");me();call("text","(Ljava/lang/String;)Ljava/lang/String;");super.visitVarInsn(ASTORE,0);}});
        patch(S+"AttributesSet",0,(m,n,d)->
            (n+d).equals("<init>(Ljava/lang/String;)V")?new V(m){public void visitMethodInsn(int o,String w,String f,String t,boolean i){super.visitMethodInsn(o,w,f,t,i);if(o==INVOKESPECIAL&&w.equals("java/lang/Object")){hit("attributes");me();super.visitVarInsn(ALOAD,1);call("attributes","(L"+S+"AttributesSet;Ljava/lang/String;)V");}}}:
            (n+d).equals("a(Ljava/lang/String;)Z")?first(m,"attribute","(L"+S+"AttributesSet;Ljava/lang/String;)Z"):
            null,"toxic_elemental","spirit_elemental");
        wrap(S+"AttributesSet","toString","()Ljava/lang/String;",(v,i)->{i.run();v.me();v.call("describe","(Ljava/lang/String;L"+S+"AttributesSet;)Ljava/lang/String;");});
        patch(S+"CharacterSheet",0,(m,n,d)->!(n+d).equals("c(L"+H+"Damage$DamageType;)Z")?null:first(m,"element","(L"+S+"CharacterSheet;Ljava/lang/Enum;)Z"));
        patch(E+"Character",0,(m,n,d)->!(n+d).equals("a(Ljava/lang/String;ILjava/lang/String;)V")?null:new V(m){int self;public void visitVarInsn(int o,int v){if(o==ALOAD)self=v;super.visitVarInsn(o,v);}
            public void visitLdcInsn(Object v){if(v.equals("flash_blue")){hit("cast");super.visitVarInsn(ALOAD,self);call("cast","(L"+E+"Character;)V");}super.visitLdcInsn(v);}});
        patch(E+"AI/AISkillUsage",0,(m,n,d)->!(n+d).equals("b(L"+E+"Final/NPC;)V")?null:instead(m,"fight","(L"+E+"Final/NPC;)V"));
        patch(G+"Rules/SkillActions",0,(m,n,d)->(n+d).equals("k(L"+E+"Character;)V")?instead(m,"wolf","(L"+E+"Character;)V"):
            (n+d).equals("a()L"+G+"TiledMap/Objects/Transition;")?new V(m){public void visitInsn(int o){if(o==ARETURN){hit("recall");call("recall","(L"+G+"TiledMap/Objects/Transition;)L"+G+"TiledMap/Objects/Transition;");}super.visitInsn(o);}}:null);
        wrap(G+"Rules/Skills","b","(Ljava/lang/String;)Z",(v,i)->{i.run();v.me();v.call("spell","(ZLjava/lang/String;)Z");});
        patch(G+"UI/ck",0,(m,n,d)->new V(m){public void visitLdcInsn(Object v){if(v.equals("gate")&&n.length()<3&&hits.get("button")==null){hit("button");me();super.visitFieldInsn(GETFIELD,G+"UI/ck","a","Ljava/lang/String;");call("button","(Ljava/lang/String;)V");}super.visitLdcInsn(v);}});
        wrap(G+"GameLogic/ScriptedAction","a","()V",(v,i)->{i.run();v.me();v.field(G+"GameLogic/ScriptedAction","type","L"+G+"GameLogic/ScriptedAction$ActionType;");v.me();v.field(G+"GameLogic/ScriptedAction","data","Ljava/lang/String;");v.call("advance","(Ljava/lang/Enum;Ljava/lang/String;)V");});
        patch(E+"Final/NPC",0,(m,n,d)->new V(m){int load,self;boolean hirge,head,init=n.equals("<init>")&&d.equals("(L"+G+"Rules/Spawn;)V");int set;
            public void visitVarInsn(int o,int v){if(o==ALOAD)load=v;super.visitVarInsn(o,v);}
            public void visitLdcInsn(Object v){if(init&&v.equals("hirge")&&hits.get("companion")==null)hirge=true;if(v.equals("_head_leather"))head=true;super.visitLdcInsn(v);}
            public void visitMethodInsn(int o,String w,String f,String t,boolean i){
                if(head&&w.equals(G+"assets/GameAssets")&&t.equals("(Ljava/lang/String;)I")){head=false;hit("head");super.visitVarInsn(ALOAD,self);call("head","(Ljava/lang/String;L"+E+"Final/NPC;)Ljava/lang/String;");}
                super.visitMethodInsn(o,w,f,t,i);
                if(hirge&&f.equals("equals")){hirge=false;hit("companion");me();super.visitFieldInsn(GETFIELD,E+"Final/NPC","spawn_id","Ljava/lang/String;");call("companion","(ZLjava/lang/String;)Z");}}
            public void visitFieldInsn(int o,String w,String f,String t){if(o==GETFIELD&&w.equals(E+"Final/NPC")&&f.equals("spawn_id"))self=load;super.visitFieldInsn(o,w,f,t);if(init&&o==PUTFIELD&&f.equals("companionSpawn")&&++set==2){hit("equip");me();call("equip","(L"+E+"Final/NPC;)V");}}});
        String[] effects={"blizzard_pink","portal_circle","splash","blizzard_fire","blizzard_shock","blizzard_slow","lazer","gas_blue"};
        patch(G+"assets/GameAssets",0,(m,n,d)->new V(m){boolean last;
            public void visitIntInsn(int o,int v){if(n.equals("<clinit>")&&v==27){v=35;hit("effects");}super.visitIntInsn(o,v);}
            public void visitLdcInsn(Object v){last=v.equals("blizzard");super.visitLdcInsn(v);}
            public void visitInsn(int o){super.visitInsn(o);if(last&&o==AASTORE){last=false;hit("effect list");for(int i=0;i<8;i++){
                super.visitFieldInsn(GETSTATIC,G+"assets/GameAssets","at","[L"+G+"assets/EffectAnimation;");super.visitIntInsn(BIPUSH,27+i);super.visitTypeInsn(NEW,G+"assets/EffectAnimation");super.visitInsn(DUP);super.visitLdcInsn(effects[i]);
                super.visitMethodInsn(INVOKESPECIAL,G+"assets/EffectAnimation","<init>","(Ljava/lang/String;)V",false);super.visitInsn(AASTORE);}}}});
        // room for the mod's portraits: 370 men and 235 women in place of 116 and 68
        patch(G+"assets/Assets",0,(m,n,d)->{boolean init=(n+d).equals("n()V"),top=(n+d).equals("b(L"+E+"Character$Gender;)I");return new V(m){public void visitIntInsn(int o,int v){
            int to=init&&v==116?370:init&&v==68?235:(init||top)&&v==115?369:(init||top)&&v==67?234:v;if(to!=v){hit("portraits");o=SIPUSH;}super.visitIntInsn(o,to);}};});
        String want="{around a=1, around b=2, around d=1, around toString=1, attribute=1, attributes=1, button=1, cast=1, companion=1, crit=1, effect list=2, effects=1, element=1, equip=1, fight=1, head=2, portraits=8, recall=2, text=1, wolf=1}";
        if(!hits.toString().equals(want))throw new Error("found "+hits);
        return done;
    }
    interface Around{void on(V v,Runnable inner);}
    /** keeps the game's method under the name NAME_steam and puts a new one around it */
    static void wrap(String cls,String name,String desc,Around h)throws Exception{
        ClassReader r=new ClassReader(bytes(cls));ClassWriter w=new ClassWriter(r,ClassWriter.COMPUTE_MAXS);int[] acc={-1};
        r.accept(new ClassVisitor(ASM8,w){
            public MethodVisitor visitMethod(int a,String n,String d,String s,String[] e){boolean it=n.equals(name)&&d.equals(desc);if(it)acc[0]=a;return super.visitMethod(a,it?n+"_steam":n,d,s,e);}
            public void visitEnd(){
                if(acc[0]<0)throw new Error("no "+cls+"."+name);hit("around "+name);boolean fixed=(acc[0]&ACC_STATIC)!=0;V v=new V(super.visitMethod(acc[0],name,desc,null,null));v.visitCode();
                h.on(v,()->{int slot=0;if(!fixed)v.visitVarInsn(ALOAD,slot++);for(Type t:Type.getArgumentTypes(desc)){v.visitVarInsn(t.getOpcode(ILOAD),slot);slot+=t.getSize();}v.visitMethodInsn(fixed?INVOKESTATIC:INVOKEVIRTUAL,cls,name+"_steam",desc,false);});
                v.visitInsn(Type.getReturnType(desc).getOpcode(IRETURN));v.visitMaxs(0,0);v.visitEnd();super.visitEnd();}},0);
        done.put(cls+".class",w.toByteArray());
    }
    /** asks JekSorrow first and returns at once when it says yes */
    static V first(MethodVisitor m,String f,String d){return new V(m){public void visitCode(){super.visitCode();hit(f);Label on=new Label();me();super.visitVarInsn(ALOAD,1);call(f,d);super.visitJumpInsn(IFEQ,on);super.visitInsn(ICONST_1);super.visitInsn(IRETURN);super.visitLabel(on);super.visitFrame(F_SAME,0,null,0,null);}};}
    static V instead(MethodVisitor m,String f,String d){hit(f);m.visitCode();m.visitVarInsn(ALOAD,0);m.visitMethodInsn(INVOKESTATIC,J,f,d,false);m.visitInsn(RETURN);m.visitMaxs(1,1);m.visitEnd();return new V(null);}
}
