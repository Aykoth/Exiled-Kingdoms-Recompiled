import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import java.util.zip.*;

/** Finds and checks the player's own Steam copy, then runs it with the port in a second Java. */
public final class Start {
    /** The Linux version and the Windows version of Steam; the game inside is the same. */
    static final String[] GAME={"exiledkingdoms.jar","exiledkingdoms.exe"};
    // As in port/start_screen.hpp: the port fits only these classes (1.3.1210).
    static final Object[][] EDITION={{"net/fdgames/ek/ExiledKingdoms.class",0xd425b8e9L,10018L},{"net/fdgames/UI/P.class",0x646f05a0L,34549L},
        {"net/fdgames/UI/x.class",0x785f0df9L,13495L},{"net/fdgames/Render/GameLevelRenderer.class",0x16762f3eL,23557L}};
    static Path find(String home)throws IOException{
        Set<Path> libraries=new LinkedHashSet<>();
        for(String s:new String[]{".local/share/Steam",".steam/steam",".var/app/com.valvesoftware.Steam/.local/share/Steam"}){
            Path steam=Paths.get(home,s);libraries.add(steam);
            Path list=steam.resolve("steamapps/libraryfolders.vdf");
            if(Files.isRegularFile(list)){Matcher m=Pattern.compile("\"path\"\\s+\"([^\"]+)\"").matcher(Files.readString(list));while(m.find())libraries.add(Paths.get(m.group(1)));}
        }
        for(Path l:libraries)for(String n:GAME){Path g=l.resolve("steamapps/common/Exiled Kingdoms").resolve(n);if(Files.isRegularFile(g))return g;}
        return null;
    }
    static String wrong(Path game){
        try(ZipFile z=new ZipFile(game.toFile())){
            for(Object[] e:EDITION){ZipEntry f=z.getEntry((String)e[0]);if(f==null||f.getCrc()!=(Long)e[1]||f.getSize()!=(Long)e[2])return "This is a different version of the game. Version 1.3.1210 from Steam is needed.\nLet Steam update the game, or verify its files.";}
            return null;
        }catch(IOException e){return "The game file is damaged or not complete.\nIn Steam, use \"Verify integrity of game files\".";}
    }
    static void fail(String text)throws Exception{
        System.err.println(text);
        for(String[] c:new String[][]{{"kdialog","--error",text},{"zenity","--error","--text="+text}})try{new ProcessBuilder(c).start().waitFor();break;}catch(IOException e){/* not there: the next one */}
        System.exit(1);
    }
    public static void main(String[] a)throws Exception{
        Path here=Paths.get(Start.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getParent();
        String home=System.getenv("HOME"),given=System.getenv("EK_GAME"),data=System.getenv("XDG_DATA_HOME");
        Path game=given!=null?Paths.get(given):find(home);
        if(game==null||!Files.isRegularFile(game))fail("Your copy of the game is needed.\nInstall Exiled Kingdoms in Steam, then start this again.");
        String w=wrong(game);if(w!=null)fail(w);
        Path own=Paths.get(data!=null&&!data.isEmpty()?data:home+"/.local/share").resolve("exiled-kingdoms-recompiled");Files.createDirectories(own.resolve("user"));
        Path log=own.resolve("log.txt");if(Files.exists(log))Files.move(log,own.resolve("log-before.txt"),StandardCopyOption.REPLACE_EXISTING);
        List<String> c=new ArrayList<>(List.of(here.resolve("java/bin/java").toString(),"-Xmx768m","-XX:+UseSerialGC","-Djek.desktop=true","-Djek.hud="+Objects.requireNonNullElse(System.getenv("EK_HUD"),"1.15"),
            "-Djek.art="+own.resolve("enhanced-art.pak"),"-Djava.library.path="+here));
        if(System.getenv("EK_JAVA_OPTIONS")!=null)c.addAll(List.of(System.getenv("EK_JAVA_OPTIONS").split(" ")));
        c.addAll(List.of("-cp",(System.getenv("EK_TEST")==null?"":System.getenv("EK_TEST")+File.pathSeparator)+here.resolve("port.jar")+File.pathSeparator+game,"OriginalGameBootHost",own.resolve("user").toString()));
        Process p=new ProcessBuilder(c).redirectErrorStream(true).redirectOutput(log.toFile()).start();
        Runtime.getRuntime().addShutdownHook(new Thread(p::destroy));
        int rc=p.waitFor();
        if(rc!=0&&rc!=143)fail("The game stopped with an error ("+rc+").\nDetails: "+log);
        Runtime.getRuntime().halt(0);
    }
}
