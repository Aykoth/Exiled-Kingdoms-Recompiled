import java.io.*;
import java.lang.invoke.MethodHandles;
import java.nio.charset.StandardCharsets;

/**
 * Enlarges the interface of the game: the HUD and the windows opened while playing. They are laid out for a smaller screen,
 * which their stage then draws over the whole one. The world, the title menu and everything else keep the real size.
 * Only the interface classes that ask for a size, and the stage, get to see another one: in memory, their "Gdx" becomes JekGdx.
 */
final class JekScale {
    static final float HUD=Float.parseFloat(System.getProperty("jek.hud","1.4"));
    static boolean playing;
    private static boolean on; // only when every class could be changed; else all keep the real size
    private static final StackWalker WALKER=StackWalker.getInstance();
    private JekScale(){}

    /** A width, height or touch position, as the class that asks for it should see it. */
    static int seen(int size){return on&&WALKER.walk(JekScale::enlarged)?Math.round(size/HUD):size;}

    private static boolean enlarged(java.util.stream.Stream<StackWalker.StackFrame> frames){
        int step=0;
        for(var i=frames.iterator();i.hasNext();){
            var f=i.next();String c=f.getClassName();
            if(step==0){if(c.contains("$Proxy"))step=1;continue;}   // ours, up to the call itself
            if(step==1){
                if(c.contains("$Proxy"))continue;
                // The first constructor of the stage asks for its layout size, the last one for the real screen.
                if(c.equals("com.badlogic.gdx.scenes.scene2d.Stage")){if(!i.hasNext())return false;f=i.next();return f.getClassName().equals("net.fdgames.UI.P")&&f.getMethodName().equals("<init>");}
                if(!c.startsWith("net.fdgames.UI."))return false;
                step=2;
            }
            if(c.equals("net.fdgames.UI.P")&&f.getMethodName().equals("<init>"))return true;
            if(c.equals("net.fdgames.a.f")||c.equals("net.fdgames.a.c"))return false;     // the title menu uses some of the same windows
        }
        return playing;
    }

    static final String CLASSES="C MainMenu.af MainMenu.A MainMenu.BackupWindow MainMenu.G MainMenu.H MainMenu.I MainMenu.K MainMenu.N MainMenu.Q MainMenu.Z MainMenu.aM MainMenu.aV MainMenu.aZ MainMenu.aa MainMenu.ad MainMenu.ag MainMenu.ar MainMenu.ba MainMenu.s O a a.E a.O a.U a.aI a.ac a.ah a.ae a.ai a.ak a.ao a.c a.az a.F a.H a.a a.aG a.d a.e aZ aj ak am b.i bN bd be aV bf bl bm cG cH cI ck cm cr c d k p x P a.D a.aB a.b aS b.a b.h bb cF cj j w";
    /** Must run before anything loads these classes. */
    static void install(){
        if(HUD==1)return;
        int done=0;
        try{
            change("com.badlogic.gdx.scenes.scene2d.Stage","com.badlogic.gdx.scenes.scene2d.Touchable");
            // In this order (host-test/interface-order.sh): checking one class can load others, which must be changed by then.
            for(String c:CLASSES.split(" ")){
                change("net.fdgames.UI."+c,"net.fdgames.UI."+home(c));++done;
            }
            on=true;OriginalGameBootHost.log("interface size "+HUD+" PASS");
        }catch(Throwable t){OriginalGameBootHost.log("interface size: "+done+" classes, then "+t);}
    }
    /** A small listener of the same package, which loads nothing else. */
    static String home(String c){return c.startsWith("MainMenu.")?"MainMenu.B":c.startsWith("a.")?"a.B":c.startsWith("b.")?"b.b":"S";}
    static void change(String name,String neighbour)throws Exception{
        ClassLoader loader=JekScale.class.getClassLoader();byte[] in;
        try(InputStream f=loader.getResourceAsStream(name.replace('.','/')+".class")){in=f.readAllBytes();}
        String all=new String(in,StandardCharsets.ISO_8859_1),old="\1\0\24com/badlogic/gdx/Gdx",now="\1\0\6JekGdx";
        int at=all.indexOf(old);if(at<0||all.indexOf(old,at+1)>=0)throw new IOException("other class "+name);
        byte[] out=(all.substring(0,at)+now+all.substring(at+old.length())).getBytes(StandardCharsets.ISO_8859_1);
        MethodHandles.privateLookupIn(Class.forName(neighbour,false,loader),MethodHandles.lookup()).defineClass(out);
    }
}
