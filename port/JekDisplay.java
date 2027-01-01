import java.io.IOException;
import java.nio.file.*;

/** Output size and the choice of pictures. The executable picks the size before Java starts; the first two files are how it learns the choice. */
final class JekDisplay {
    private static Path big,starting,plain;
    private static long frames;
    private static int scale=1;
    private static boolean art;
    static int scale(){return scale;}
    /** Files.exists answers no for files that are there on the PS5; File.exists is right. */
    private static boolean there(Path p){return p.toFile().exists();}
    static void init(Path root,int outputScale){
        big=root.resolve("ps5-use-4k");starting=root.resolve("ps5-4k-starting");scale=outputScale;
        plain=root.resolve("ps5-use-original-art");
    }
    /** Looks for the player's enhanced pictures beside the game. */
    static void openArt(Path pack){
        if(JekModes.art==null)JekModes.art=Files.isRegularFile(pack)&&GdxGlDispatch.nArtOpen(pack.toString(),scale)!=0;art=JekModes.art;
        GdxGlDispatch.nArtUse(!there(plain));
        OriginalGameBootHost.log("enhanced art "+(art?"found":"not installed or not usable")+", "+artText());
    }
    private static final int[] state=new int[5];
    static String artState(){
        if(!art)return "";
        GdxGlDispatch.nArtState(state);
        return " art="+(there(plain)?"off":"on")+",pictures "+state[0]+",loaded "+state[1]+",dropped "+state[2]+",blocks "+state[3]+(state[4]!=0?",REFUSED":"");
    }
    static boolean hasArt(){return art;}
    static String artText(){return "Artwork:  "+(art&&!there(plain)?"Enhanced":"Original");}
    /** Works at once: both kinds stay loaded. */
    static void nextArt(){
        try{if(!Files.deleteIfExists(plain))Files.createFile(plain);GdxGlDispatch.nArtUse(!there(plain));OriginalGameBootHost.log(artText());}
        catch(IOException e){OriginalGameBootHost.log("cannot save the artwork choice "+e);}
    }
    static String size="";
    /** PC version: full screen or a window. Start reads the file before the game begins. */
    private static Path window(){return plain.resolveSibling("pc-window");}
    static String windowText(){return "Screen:  "+(there(window())?"Window":"Full screen");}
    static void nextWindow(){
        try{if(!Files.deleteIfExists(window()))Files.createFile(window());OriginalGameBootHost.log(windowText());}
        catch(IOException e){OriginalGameBootHost.log("cannot save the window choice "+e);}
    }
    static String now(){return size;}
    static String text(){return "Resolution:  "+(there(big)?"4K":"1080p");}
    static void next(){
        try{if(!Files.deleteIfExists(big))Files.createFile(big);OriginalGameBootHost.log(text());}
        catch(IOException e){OriginalGameBootHost.log("cannot save the resolution "+e);}
    }
    /** After two seconds of pictures the 4K start counts as good. */
    static void frame(){
        if(++frames==120)try{Files.deleteIfExists(starting);}catch(IOException e){OriginalGameBootHost.log("4K start mark "+e);}
    }
}
