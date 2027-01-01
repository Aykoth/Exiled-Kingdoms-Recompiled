import jdk.internal.org.objectweb.asm.*;import java.io.*;import java.util.*;
import static jdk.internal.org.objectweb.asm.Opcodes.*;
/** Puts JekQuests around the game's conversation window, in memory. */
public class JekQuestPatch{
    private static final String W="net/fdgames/UI/x",C=W+".class";
    public static Map<String,byte[]> apply(ClassLoader game)throws Exception{
        byte[] b;try(InputStream i=game.getResourceAsStream(C)){b=i.readAllBytes();}
        ClassReader r=new ClassReader(b);ClassWriter w=new ClassWriter(r,ClassWriter.COMPUTE_MAXS);int[] n={0};
        r.accept(new ClassVisitor(ASM8,w){
            public MethodVisitor visitMethod(int a,String name,String d,String s,String[] e){
                boolean it=name.equals("b")&&d.equals("(I)V")&&(a&ACC_STATIC)==0;if(it)n[0]++;
                return super.visitMethod(a,it?"b_steam":name,d,s,e);}
            public void visitEnd(){
                MethodVisitor v=super.visitMethod(ACC_PRIVATE,"b","(I)V",null,null);v.visitCode();
                v.visitVarInsn(ALOAD,0);v.visitVarInsn(ALOAD,0);v.visitVarInsn(ILOAD,1);v.visitMethodInsn(INVOKESTATIC,"JekQuests","next","(L"+W+";I)I",false);
                v.visitMethodInsn(INVOKESPECIAL,W,"b_steam","(I)V",false);
                v.visitVarInsn(ALOAD,0);v.visitMethodInsn(INVOKESTATIC,"JekQuests","shown","(L"+W+";)V",false);
                v.visitInsn(RETURN);v.visitMaxs(0,0);v.visitEnd();super.visitEnd();}},0);
        if(n[0]!=1)throw new Error("the conversation window is different in this game");
        Map<String,byte[]> all=new HashMap<>(Map.of(C,w.toByteArray()));saves(game,all);return all;
    }
    /** The GOG copy (1.3.1175) shows a save of the Steam copy (1.3.1210) as an empty place, although both are written the same way. */
    private static void saves(ClassLoader game,Map<String,byte[]> all)throws Exception{
        String c="net/fdgames/Helpers/Serializer.class";byte[] b;try(InputStream i=game.getResourceAsStream(c)){b=i.readAllBytes();}
        ClassReader r=new ClassReader(b);ClassWriter w=new ClassWriter(r,0);int[] n={0};
        r.accept(new ClassVisitor(ASM8,w){
            public MethodVisitor visitMethod(int a,String name,String d,String s,String[] e){
                MethodVisitor m=super.visitMethod(a,name,d,s,e);
                return !name.equals("h")||!d.equals("(Ljava/lang/String;)Z")?m:new MethodVisitor(ASM8,m){
                    public void visitLdcInsn(Object o){if("1.3.1175".equals(o)){o="1.3.1210";n[0]++;}super.visitLdcInsn(o);}};}},0);
        if(n[0]==1)all.put(c,w.toByteArray());
    }
}
