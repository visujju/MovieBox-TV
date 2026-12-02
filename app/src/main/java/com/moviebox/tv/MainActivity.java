package com.moviebox.tv;

import android.os.Bundle;
import android.view.KeyEvent;
import android.view.MotionEvent;
import androidx.appcompat.app.AppCompatActivity;
import com.termux.terminal.TerminalSession;
import com.termux.terminal.TerminalSessionClient;
import com.termux.view.TerminalView;
import com.termux.view.TerminalViewClient;
import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends AppCompatActivity implements TerminalViewClient, TerminalSessionClient {
    private TerminalView terminalView;
    private TerminalSession terminalSession;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        terminalView = new TerminalView(this, null);
        terminalView.setTerminalViewClient(this);
        terminalView.setTextSize(26);
        terminalView.setFocusable(true);
        terminalView.setFocusableInTouchMode(true);
        setContentView(terminalView);
        terminalView.requestFocus();

        String binPath = getApplicationInfo().nativeLibraryDir + "/libmoviebox.so";
        File homeDir = getFilesDir();
        File binDir = new File(homeDir, "bin");
        binDir.mkdirs();

        File bridge = new File(binDir, "termux-open");
        try (FileOutputStream fos = new FileOutputStream(bridge)) {
            String script = "#!/system/bin/sh\nURL=\"\"\nfor arg in \"$@\"; do\n  case \"$arg\" in http://*|https://*) URL=\"$arg\" ;; esac\ndone\nif [ -n \"$URL\" ]; then\n  /system/bin/am start -a android.intent.action.VIEW -d \"$URL\" -t \"video/*\"\nfi\n";
            fos.write(script.getBytes(StandardCharsets.UTF_8));
            bridge.setExecutable(true);
        } catch (Exception ignored) {}

        String[] env = new String[]{
                "HOME=" + homeDir.getAbsolutePath(),
                "TMPDIR=" + getCacheDir().getAbsolutePath(),
                "PATH=" + binDir.getAbsolutePath() + ":/system/bin:/system/xbin",
                "TERM=xterm-256color",
                "MOVIEBOX_PLAYER=android",
                "MOVIEBOX_NO_IMAGE=1"
        };

        terminalSession = new TerminalSession(binPath, homeDir.getAbsolutePath(), new String[]{binPath}, env, 2000, this);
        terminalView.attachSession(terminalSession);
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN && terminalSession != null) {
            switch (event.getKeyCode()) {
                case KeyEvent.KEYCODE_DPAD_UP: terminalSession.write("\u001b[A"); return true;
                case KeyEvent.KEYCODE_DPAD_DOWN: terminalSession.write("\u001b[B"); return true;
                case KeyEvent.KEYCODE_DPAD_RIGHT: terminalSession.write("\u001b[C"); return true;
                case KeyEvent.KEYCODE_DPAD_LEFT: terminalSession.write("\u001b[D"); return true;
                case KeyEvent.KEYCODE_DPAD_CENTER:
                case KeyEvent.KEYCODE_ENTER: terminalSession.write("\r"); return true;
                case KeyEvent.KEYCODE_BACK: terminalSession.write("\u001b"); return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override public float onScale(float scale) { return 1.0f; }
    @Override public void onSingleTapUp(MotionEvent e) { terminalView.requestFocus(); }
    @Override public boolean shouldBackButtonBeMappedToEscape() { return true; }
    @Override public boolean shouldEnforceCharBasedInput() { return true; }
    @Override public boolean shouldUseCtrlSpaceWorkaround() { return false; }
    @Override public boolean isTerminalViewSelected() { return true; }
    @Override public void copyModeChanged(boolean copyMode) {}
    @Override public boolean onKeyDown(int keyCode, KeyEvent e, TerminalSession session) { return false; }
    @Override public boolean onKeyUp(int keyCode, KeyEvent e) { return false; }
    @Override public boolean onLongPress(MotionEvent event) { return false; }
    @Override public boolean readControlKey() { return false; }
    @Override public boolean readAltKey() { return false; }
    @Override public boolean readShiftKey() { return false; }
    @Override public boolean readFnKey() { return false; }
    @Override public boolean onCodePoint(int codePoint, boolean ctrlDown, TerminalSession session) { return false; }
    @Override public void onEmulatorSet() {}
    @Override public void logError(String tag, String message) {}
    @Override public void logWarn(String tag, String message) {}
    @Override public void logInfo(String tag, String message) {}
    @Override public void logDebug(String tag, String message) {}
    @Override public void logVerbose(String tag, String message) {}
    @Override public void logStackTraceWithMessage(String tag, String message, Exception e) {}
    @Override public void logStackTrace(String tag, Exception e) {}
    @Override public void onTextChanged(TerminalSession changedSession) { terminalView.onScreenUpdated(); }
    @Override public void onTitleChanged(TerminalSession changedSession) {}
    @Override public void onSessionFinished(TerminalSession finishedSession) { finish(); }
    @Override public void onCopyTextToClipboard(TerminalSession session, String text) {}
    @Override public void onPasteTextFromClipboard(TerminalSession session) {}
    @Override public void onBell(TerminalSession session) {}
    @Override public void onColorsChanged(TerminalSession session) {}
    @Override public void onTerminalCursorStateChange(boolean state) {}
    @Override public Integer getTerminalCursorStyle() { return 0; }
}
