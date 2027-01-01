/** Native controller, text entry and quit state. Polled once per frame by the graphics thread. */
final class JekPad {
    static final int CONNECTED=1,QUIT=2,KEYBOARD=4,TEXT_DONE=8;
    static final int CROSS=0,CIRCLE=1,SQUARE=2,TRIANGLE=3,TOUCHPAD=4,OPTIONS=6,L3=7,R3=8,L1=9,R1=10,UP=11,DOWN=12,LEFT=13,RIGHT=14,L2=15,R2=16;
    /** flags, button bits, then six axes: LX LY RX RY L2 R2. */
    static final int[] state=new int[8];
    static String open(){return nOpen();}
    static void poll(){nPoll(state);}
    static void textInput(boolean on){nTextInput(on);}
    static String takeText(){return nTakeText();}
    static void close(){nClose();}
    private static native String nOpen();
    private static native void nPoll(int[] out);
    private static native void nTextInput(boolean on);
    private static native String nTakeText();
    private static native void nClose();
    private JekPad(){}
}
