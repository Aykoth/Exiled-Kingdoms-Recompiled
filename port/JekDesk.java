/** The Steam Deck (Linux) version: other button names, a screen of its own size. Off on the PS5. */
final class JekDesk {
    static final boolean ON=Boolean.getBoolean("jek.desktop");
    /** The PC version: mouse and keyboard as in the original game, and the controller for whoever picks it up. */
    static final boolean PC=Boolean.getBoolean("jek.pc");
    static String button(String name){
        if(!ON)return name;
        switch(name){
            case "Cross":return "A";case "Circle":return "B";case "Square":return "X";case "Triangle":return "Y";case "Touchpad":return "View";
            default:return name;
        }
    }
    /** The same names within the tips. */
    static String tip(String text){
        if(!ON)return text;
        for(String n:new String[]{"Cross","Circle","Square","Triangle"})text=text.replace(n,button(n)); // the tips use these words for nothing else
        return text.replace("[BLUE]Cruz[]","[BLUE]A[]").replace("pulsa Cruz","pulsa A").replace("[BLUE]X[]","[BLUE]A[]").replace("pressione X","pressione A").replace("[BLUE]Options","[BLUE]Menu").replace("[BLUE]touchpad[]","[BLUE]View[]").replace("[BLUE]panel táctil[]","[BLUE]View[]");
    }
    private JekDesk(){}
}
