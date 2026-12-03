package com.moviebox.tv;

import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.KeyEvent;
import android.widget.ScrollView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public class MainActivity extends AppCompatActivity {
    private TextView screenView;
    private ScrollView scrollView;
    private OutputStream processIn;
    private Process process;
    private final StringBuilder buffer = new StringBuilder();
    private final Handler uiHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(Color.parseColor("#0D0D14"));
        scrollView.setFocusable(true);
        scrollView.requestFocus();

        screenView = new TextView(this);
        screenView.setTextColor(Color.parseColor("#E8EAED"));
        screenView.setTypeface(Typeface.MONOSPACE);
        screenView.setTextSize(15f);
        screenView.setPadding(32, 24, 32, 24);
        scrollView.addView(screenView);
        setContentView(scrollView);
        startMovieBox();
    }

    private void startMovieBox() {
        new Thread(() -> {
            try {
                String binPath = getApplicationInfo().nativeLibraryDir + "/libmoviebox.so";
                File homeDir = getFilesDir();
                File binDir = new File(homeDir, "bin");
                binDir.mkdirs();

                File bridge = new File(binDir, "termux-open");
                try (FileOutputStream fos = new FileOutputStream(bridge)) {
                    String script = "#!/system/bin/sh\nURL=\"\"\nfor arg in \"$@\"; do\n  case \"$arg\" in http://*|https://*) URL=\"$arg\" ;; esac\ndone\nif [ -n \"$URL\" ]; then\n  /system/bin/am start -a android.intent.action.VIEW -d \"$URL\" -t \"video/*\"\nfi\n";
                    fos.write(script.getBytes(StandardCharsets.UTF_8));
                    bridge.setExecutable(true);
                }

                String ptyPath = getApplicationInfo().nativeLibraryDir + "/libptyrun.so";
                    ProcessBuilder pb = new ProcessBuilder(ptyPath, binPath);
                pb.directory(homeDir);
                pb.redirectErrorStream(true);
                Map<String, String> env = pb.environment();
                env.put("HOME", homeDir.getAbsolutePath());
                    env.put("XDG_CONFIG_HOME", homeDir.getAbsolutePath());
                    env.put("XDG_CACHE_HOME", getCacheDir().getAbsolutePath());
                    env.put("XDG_DATA_HOME", homeDir.getAbsolutePath());
                    env.put("RUST_BACKTRACE", "1");
                env.put("TMPDIR", getCacheDir().getAbsolutePath());
                env.put("PATH", binDir.getAbsolutePath() + ":/system/bin:/system/xbin");
                env.put("TERM", "xterm-256color");
                    env.put("LD_PRELOAD", getApplicationInfo().nativeLibraryDir + "/libfix.so");
                env.put("NO_COLOR", "1");
                env.put("MOVIEBOX_PLAYER", "android");
                env.put("MOVIEBOX_NO_IMAGE", "1");
                    env.put("MOVIEBOX_LOG", "trace");

                process = pb.start();
                processIn = process.getOutputStream();

                InputStream is = process.getInputStream();
                byte[] data = new byte[4096];
                int n;
                while ((n = is.read(data)) != -1) {
                    String chunk = new String(data, 0, n, StandardCharsets.UTF_8)
                            .replaceAll("\u001B\\[[;?0-9]*[a-zA-Z]", "");
                    synchronized (buffer) {
                        if (chunk.contains("\u001B[2J") || chunk.contains("\f")) {
                            buffer.setLength(0);
                        }
                        buffer.append(chunk);
                        if (buffer.length() > 16000) {
                            buffer.delete(0, buffer.length() - 16000);
                        }
                    }
                    uiHandler.post(() -> {
                        synchronized (buffer) {
                            screenView.setText(buffer.toString());
                        }
                        scrollView.fullScroll(ScrollView.FOCUS_DOWN);
                    });
                }
            } catch (Exception e) {
                uiHandler.post(() -> screenView.setText("Launch error: " + e.getMessage()));
            }
        }).start();
    }

    private void sendKey(String seq) {
        if (processIn == null) return;
        new Thread(() -> {
            try {
                processIn.write(seq.getBytes(StandardCharsets.UTF_8));
                processIn.flush();
            } catch (Exception ignored) {}
        }).start();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            switch (event.getKeyCode()) {
                case KeyEvent.KEYCODE_DPAD_UP: sendKey("\u001b[A"); return true;
                case KeyEvent.KEYCODE_DPAD_DOWN: sendKey("\u001b[B"); return true;
                case KeyEvent.KEYCODE_DPAD_RIGHT: sendKey("\u001b[C"); return true;
                case KeyEvent.KEYCODE_DPAD_LEFT: sendKey("\u001b[D"); return true;
                case KeyEvent.KEYCODE_DPAD_CENTER:
                case KeyEvent.KEYCODE_ENTER: sendKey("\n"); return true;
                case KeyEvent.KEYCODE_BACK: sendKey("\u001b"); return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    protected void onDestroy() {
        if (process != null) process.destroy();
        super.onDestroy();
    }
}
