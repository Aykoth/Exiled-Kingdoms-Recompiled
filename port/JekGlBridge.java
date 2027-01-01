// SPDX-License-Identifier: Apache-2.0
/** Minimal standalone SDL Java GL context ABI. No game or assets. */
public final class JekGlBridge implements AutoCloseable {
    static { System.loadLibrary("jekglbridge"); }
    private final Thread owner = Thread.currentThread();
    private boolean open;
    public JekGlBridge() { nativeOpen(); open = true; }
    private void requireOwner() {
        if (Thread.currentThread() != owner) throw new IllegalStateException("GL context belongs to a different thread");
        if (!open) throw new IllegalStateException("GL context is closed");
    }
    public String version() { requireOwner(); return nativeVersion(); }
    public int clearAndRead(float r, float g, float b, float a) {
        requireOwner(); return nativeClearAndRead(r,g,b,a);
    }
    public int drawableWidth() { requireOwner(); return nativeDrawableSize(true); }
    public int drawableHeight() { requireOwner(); return nativeDrawableSize(false); }
    public void present() { requireOwner(); nativePresent(); }
    @Override public void close() {
        if (!open) return;
        requireOwner(); nativeClose(); open = false;
    }
    private static native void nativeOpen();
    private static native String nativeVersion();
    private static native int nativeClearAndRead(float r, float g, float b, float a);
    private static native int nativeDrawableSize(boolean width);
    private static native void nativePresent();
    private static native void nativeClose();
}
