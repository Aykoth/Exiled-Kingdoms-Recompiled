import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;
import java.util.zip.*;

/** Finds and checks the player's own copy from Steam or GOG, then runs it with the port in a second Java. */
public final class Start {
    /** The Linux version and the Windows version of Steam; the game inside is the same. */
    static final String[] GAME={"exiledkingdoms.jar","exiledkingdoms.exe"};
    // As in port/start_screen.hpp: the port fits only these classes, 1.3.1210 from Steam and 1.3.1175 from GOG.
    static final Object[][] EDITION={{"net/fdgames/ek/ExiledKingdoms.class",0xd425b8e9L,10018L,0x116bab20L,9957L},{"net/fdgames/UI/P.class",0x646f05a0L,34549L,0x646f05a0L,34549L},
        {"net/fdgames/UI/x.class",0x785f0df9L,13495L,0x785f0df9L,13495L},{"net/fdgames/Render/GameLevelRenderer.class",0x16762f3eL,23557L,0xc9077218L,23445L}};
    static final boolean WINDOWS=System.getProperty("os.name").startsWith("Windows");
    /** Where Steam is, from its own entry in the registry, then the usual folder. */
    static List<String> steam(){
        List<String> all=new ArrayList<>();
        registry(all,"HKCU\\Software\\Valve\\Steam","SteamPath");registry(all,"HKLM\\SOFTWARE\\WOW6432Node\\Valve\\Steam","InstallPath");
        all.add("C:\\Program Files (x86)\\Steam");return all;
    }
    private static void registry(List<String> all,String key,String value){
        try{
            Process p=new ProcessBuilder("reg","query",key,"/v",value).redirectErrorStream(true).start();
            String out=new String(p.getInputStream().readAllBytes(),System.getProperty("sun.jnu.encoding","Cp1252"));
            Matcher m=Pattern.compile("REG_SZ\\s+(.+)").matcher(out);if(m.find())all.add(m.group(1).trim());
        }catch(IOException e){/* not there */}
    }
    /** Where GOG's installer, GOG Galaxy and Heroic put the game. */
    static List<String> gog(String home){
        List<String> all=new ArrayList<>();
        if(WINDOWS){
            registry(all,"HKLM\\SOFTWARE\\WOW6432Node\\GOG.com\\Games\\1091791464","path");
            all.addAll(List.of("C:\\GOG Games\\Exiled Kingdoms","C:\\Program Files (x86)\\GOG Galaxy\\Games\\Exiled Kingdoms"));
        }else for(String s:new String[]{"GOG Games","Games/Heroic"})for(String t:new String[]{"","/game"})all.add(home+"/"+s+"/Exiled Kingdoms"+t);
        return all;
    }
    static Path find(String home)throws IOException{
        Set<Path> libraries=new LinkedHashSet<>();
        for(String s:WINDOWS?steam().toArray(new String[0]):new String[]{".local/share/Steam",".steam/steam",".var/app/com.valvesoftware.Steam/.local/share/Steam"}){
            Path steam=WINDOWS?Paths.get(s):Paths.get(home,s);libraries.add(steam);
            Path list=steam.resolve("steamapps/libraryfolders.vdf");
            if(Files.isRegularFile(list)){Matcher m=Pattern.compile("\"path\"\\s+\"([^\"]+)\"").matcher(Files.readString(list));while(m.find())libraries.add(Paths.get(m.group(1).replace("\\\\","\\")));}
        }
        for(Path l:libraries)for(String n:GAME){Path g=l.resolve("steamapps/common/Exiled Kingdoms").resolve(n);if(Files.isRegularFile(g))return g;}
        for(String s:gog(home))for(String n:GAME){Path g=Paths.get(s).resolve(n);if(Files.isRegularFile(g))return g;}
        return null;
    }
    static String wrong(Path game){
        try(ZipFile z=new ZipFile(game.toFile())){
            for(int k=1;k<5;k+=2){ // Steam, GOG
                boolean fits=true;
                for(Object[] e:EDITION){ZipEntry f=z.getEntry((String)e[0]);fits&=f!=null&&f.getCrc()==(Long)e[k]&&f.getSize()==(Long)e[k+1];}
                if(fits)return null;
            }
            return "This is a different version of the game. Needed is 1.3.1210 from Steam or 1.3.1175 from GOG.\nLet Steam or GOG Galaxy update the game, or repair its files.";
        }catch(IOException e){return "The game file is damaged or not complete.\nRepair it in Steam or GOG Galaxy, or install it again.";}
    }
    static void fail(String text)throws Exception{
        System.err.println(text);
        if(WINDOWS){window();javax.swing.JOptionPane.showMessageDialog(null,text,NAME,javax.swing.JOptionPane.ERROR_MESSAGE);System.exit(1);}
        for(String[] c:new String[][]{{"kdialog","--error",text},{"zenity","--error","--text="+text}})try{new ProcessBuilder(c).start().waitFor();break;}catch(IOException e){/* not there: the next one */}
        System.exit(1);
    }
    private static java.awt.DisplayMode screen(){return java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getDefaultScreenDevice().getDisplayMode();}
    /** The interface keeps its size on larger screens. 3840 x 2160 is drawn as 1920 x 1080 with four times the points. */
    static String size(){
        int w=screen().getWidth(),h=screen().getHeight();if(Files.exists(Paths.get(System.getenv("LOCALAPPDATA"),"exiled-kingdoms-recompiled","user","pc-window"))){w=w*4/5;h=h*4/5;}
        if(w==3840&&h==2160){w/=2;h/=2;}
        return String.format(Locale.ROOT,"%.2f",Math.min(Math.max(1.0,1.2*h/1080),w/1113.0)); // the widest window needs 1113
    }
    static final String NAME="Exiled Kingdoms Recompiled";
    static void window(){try{javax.swing.UIManager.setLookAndFeel(javax.swing.UIManager.getSystemLookAndFeelClassName());}catch(Exception e){/* the plain look then */}}
    /** Not in the usual folders: the player shows where it is, once. */
    static Path ask(Path remembered)throws IOException{
        if(Files.isRegularFile(remembered)){Path p=Paths.get(Files.readString(remembered).trim());if(Files.isRegularFile(p))return p;}
        window();
        if(javax.swing.JOptionPane.showConfirmDialog(null,"Exiled Kingdoms was not found.\nInstall it from Steam or GOG, or press OK to choose your exiledkingdoms.exe.",NAME,javax.swing.JOptionPane.OK_CANCEL_OPTION)!=0)System.exit(0);
        var f=new javax.swing.JFileChooser();f.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("exiledkingdoms.exe","exe","jar"));
        if(f.showOpenDialog(null)!=javax.swing.JFileChooser.APPROVE_OPTION)System.exit(0);
        Path p=f.getSelectedFile().toPath();String w=wrong(p);
        if(w==null)Files.writeString(remembered,p.toString());
        return p;
    }
    public static void main(String[] a)throws Exception{
        Path here=Paths.get(Start.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getParent();
        String home=System.getenv("HOME"),given=System.getenv("EK_GAME"),data=System.getenv(WINDOWS?"LOCALAPPDATA":"XDG_DATA_HOME");
        Path game=given!=null?Paths.get(given):find(home);
        Path own=Paths.get(data!=null&&!data.isEmpty()?data:home+"/.local/share").resolve("exiled-kingdoms-recompiled");Files.createDirectories(own.resolve("user"));
        if(game==null&&Files.isRegularFile(own.resolve(GAME[1])))game=own.resolve(GAME[1]);
        if(WINDOWS&&(game==null||!Files.isRegularFile(game)))game=ask(own.resolve("game.txt"));
        if(game==null||!Files.isRegularFile(game))fail("Your copy of the game is needed.\nInstall Exiled Kingdoms from Steam or GOG, then start this again."+(WINDOWS?"":"\nIf it is somewhere else, copy exiledkingdoms.exe to "+own+"/"));
        String w=wrong(game);if(w!=null)fail(w);
        Path log=own.resolve("log.txt");if(Files.exists(log))Files.move(log,own.resolve("log-before.txt"),StandardCopyOption.REPLACE_EXISTING);
        List<String> c=new ArrayList<>(List.of(here.resolve(WINDOWS?"java/bin/javaw.exe":"java/bin/java").toString(),"-Xmx768m","-XX:+UseSerialGC","-Djek.desktop=true","-Djek.hud="+Objects.requireNonNullElse(System.getenv("EK_HUD"),WINDOWS?size():"1.15"),
            "-Djek.art="+(Files.isRegularFile(here.resolve("enhanced-art.pak"))?here:own).resolve("enhanced-art.pak"),"-Djek.sorrow="+(Files.isRegularFile(here.resolve("sorrow-mod.zip"))?here:own).resolve("sorrow-mod.zip"),
            "--add-opens=java.base/jdk.internal.loader=ALL-UNNAMED","--add-exports=java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED","-Djava.library.path="+here));
        if(WINDOWS||System.getenv("EK_PC")!=null)c.add("-Djek.pc=true");
        if(System.getenv("EK_JAVA_OPTIONS")!=null)c.addAll(List.of(System.getenv("EK_JAVA_OPTIONS").split(" ")));
        c.addAll(List.of("-cp",(System.getenv("EK_TEST")==null?"":System.getenv("EK_TEST")+File.pathSeparator)+here.resolve("port.jar")+File.pathSeparator+game,"JekModes",own.resolve("user").toString()));
        ProcessBuilder b=new ProcessBuilder(c).redirectErrorStream(true).redirectOutput(log.toFile());
        if(WINDOWS&&Files.exists(own.resolve("user/pc-window"))){var m=screen();b.environment().putIfAbsent("JEK_SIZE",Math.max(1024,m.getWidth()*4/5)/2*2+"x"+Math.max(600,m.getHeight()*4/5)/2*2);}
        Process p=b.start();
        Runtime.getRuntime().addShutdownHook(new Thread(p::destroy));
        int rc=p.waitFor();
        if(rc!=0&&rc!=143)fail("The game stopped with an error ("+rc+").\nDetails: "+log);
        Runtime.getRuntime().halt(0);
    }
}
