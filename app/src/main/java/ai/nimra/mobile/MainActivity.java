package ai.nimra.mobile;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Locale;
import java.text.Normalizer;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final int SPEECH_REQUEST = 101;
    private static final int WAKE_PERMISSION_REQUEST = 202;
    private static final String CHAT_URL = "https://api-v2.appdeploy.ai/app/nimra-ai-097657/api/chat";
    private TextView chatLog;
    private EditText messageInput;
    private ScrollView chatScroll;
    private TextToSpeech tts;
    private final ExecutorService network = Executors.newSingleThreadExecutor();
    private final JSONArray history = new JSONArray();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        tts = new TextToSpeech(this, result -> {
            if (result == TextToSpeech.SUCCESS) tts.setLanguage(new Locale("ur", "PK"));
        });

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(20, 22, 20, 14);
        android.graphics.drawable.GradientDrawable bg = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF080D20, 0xFF111936, 0xFF170F32});
        root.setBackground(bg);

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);
        TextView brand = new TextView(this);
        brand.setText("N I M R A");
        brand.setTextColor(0xFFFFFFFF);
        brand.setTextSize(23);
        brand.setTypeface(null, android.graphics.Typeface.BOLD);
        header.addView(brand, new LinearLayout.LayoutParams(0, -2, 1f));

        Button menuButton = new Button(this);
        menuButton.setText("☰");
        menuButton.setTextColor(0xFFE8E9FF);
        menuButton.setTextSize(20);
        menuButton.setBackground(tint(0xFF252B50, 18));
        menuButton.setOnClickListener(v -> {
            android.widget.PopupMenu popup = new android.widget.PopupMenu(this, menuButton);
            popup.getMenu().add("Update Nimra").setOnMenuItemClickListener(item -> {
                NimraUpdater.checkAndUpdate(this);
                return true;
            });
            popup.getMenu().add("Open Installed Apps").setOnMenuItemClickListener(item -> {
                showInstalledApps();
                return true;
            });
            popup.getMenu().add("Start Wake Word (Nimra)").setOnMenuItemClickListener(item -> {
                startWakeWordFeature();
                return true;
            });
            popup.getMenu().add("Stop Wake Word").setOnMenuItemClickListener(item -> {
                stopService(new Intent(this, NimraWakeService.class));
                Toast.makeText(this, "Nimra wake word stopped", Toast.LENGTH_SHORT).show();
                return true;
            });
            popup.getMenu().add("Mobile Control Help / Status").setOnMenuItemClickListener(item -> {
                showMobileControlHelp();
                return true;
            });
            popup.getMenu().add("Enable Mobile Control").setOnMenuItemClickListener(item -> {
                openAccessibilitySettings();
                return true;
            });
            popup.show();
        });
        header.addView(menuButton, new LinearLayout.LayoutParams(54, 48));
        root.addView(header, matchWrap());

        TextView subtitle = new TextView(this);
        subtitle.setText("PERSONAL AI ASSISTANT  •  ONLINE");
        subtitle.setTextColor(0xFF8D9DDF);
        subtitle.setTextSize(10);
        subtitle.setLetterSpacing(0.12f);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subParams = matchWrap();
        subParams.topMargin = 4;
        root.addView(subtitle, subParams);

        // Futuristic system-status panel inspired by the NIMRA web dashboard.
        LinearLayout statusPanel = new LinearLayout(this);
        statusPanel.setOrientation(LinearLayout.HORIZONTAL);
        statusPanel.setGravity(Gravity.CENTER_VERTICAL);
        statusPanel.setPadding(14, 10, 14, 10);
        statusPanel.setBackground(tint(0xCC14243B, 18));
        LinearLayout.LayoutParams statusParams = matchWrap();
        statusParams.topMargin = 14;
        statusParams.bottomMargin = 4;
        root.addView(statusPanel, statusParams);
        TextView statusDot = new TextView(this);
        statusDot.setText("●");
        statusDot.setTextColor(0xFF38E6C4);
        statusDot.setTextSize(17);
        statusPanel.addView(statusDot, new LinearLayout.LayoutParams(-2, -2));
        LinearLayout statusText = new LinearLayout(this);
        statusText.setOrientation(LinearLayout.VERTICAL);
        statusText.setPadding(10, 0, 0, 0);
        statusPanel.addView(statusText, new LinearLayout.LayoutParams(0, -2, 1f));
        TextView statusTitle = new TextView(this);
        statusTitle.setText("NIMRA SYSTEM");
        statusTitle.setTextColor(0xFFEAFBFF);
        statusTitle.setTextSize(11);
        statusTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        statusText.addView(statusTitle, matchWrap());
        TextView statusSubtitle = new TextView(this);
        statusSubtitle.setText("AI CORE  •  VOICE INTERFACE");
        statusSubtitle.setTextColor(0xFF70B9D0);
        statusSubtitle.setTextSize(9);
        statusSubtitle.setLetterSpacing(0.08f);
        statusText.addView(statusSubtitle, matchWrap());
        TextView modeLabel = new TextView(this);
        modeLabel.setText("READY");
        modeLabel.setTextColor(0xFF38E6C4);
        modeLabel.setTextSize(9);
        modeLabel.setTypeface(null, android.graphics.Typeface.BOLD);
        statusPanel.addView(modeLabel, new LinearLayout.LayoutParams(-2, -2));

        LinearLayout orbArea = new LinearLayout(this);
        orbArea.setGravity(Gravity.CENTER);
        orbArea.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams orbAreaParams = new LinearLayout.LayoutParams(-1, 0, 0.9f);
        orbAreaParams.topMargin = 8;
        root.addView(orbArea, orbAreaParams);

        TextView orb = new TextView(this);
        orb.setText("N");
        orb.setTextColor(0xFFFFFFFF);
        orb.setTextSize(48);
        orb.setTypeface(null, android.graphics.Typeface.BOLD);
        orb.setGravity(Gravity.CENTER);
        android.graphics.drawable.GradientDrawable orbBg = new android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TL_BR,
                new int[]{0xFF25C7F7, 0xFF5367F5, 0xFF9B4DDF});
        orbBg.setShape(android.graphics.drawable.GradientDrawable.OVAL);
        orbBg.setStroke(4, 0xFF8B9BFF);
        orb.setBackground(orbBg);
        if (android.os.Build.VERSION.SDK_INT >= 21) {
            orb.setElevation(18);
            orb.setTranslationZ(10);
        }
        orbArea.addView(orb, new LinearLayout.LayoutParams(154, 154));
        orb.setContentDescription("Tap to speak with Nimra");
        orb.setOnClickListener(v -> listen());
        orb.animate().scaleX(1.045f).scaleY(1.045f).setDuration(1150)
                .withEndAction(() -> orb.animate().scaleX(1f).scaleY(1f)
                        .setDuration(1150).start()).start();

        TextView listeningHint = new TextView(this);
        listeningHint.setText("TAP THE ORB TO SPEAK");
        listeningHint.setTextColor(0xFF55D9E8);
        listeningHint.setTextSize(11);
        listeningHint.setLetterSpacing(0.22f);
        LinearLayout.LayoutParams hintParams = matchWrap();
        hintParams.topMargin = 16;
        orbArea.addView(listeningHint, hintParams);

        TextView chatTitle = new TextView(this);
        chatTitle.setText("  LIVE CONVERSATION");
        chatTitle.setTextColor(0xFF55D9E8);
        chatTitle.setTextSize(11);
        chatTitle.setTypeface(null, android.graphics.Typeface.BOLD);
        root.addView(chatTitle, matchWrap());

        chatScroll = new ScrollView(this);
        chatScroll.setFillViewport(true);
        chatLog = new TextView(this);
        chatLog.setText("Nimra: Assalam-o-Alaikum! Main Nimra hoon. Aap mujh se Roman Urdu, Urdu ya English mein baat kar sakte hain.\\n");
        chatLog.setTextColor(0xFFE8ECFF);
        chatLog.setTextSize(14);
        chatLog.setLineSpacing(5, 1.0f);
        chatLog.setPadding(14, 12, 14, 12);
        android.graphics.drawable.GradientDrawable chatBg = tint(0xB51C2547, 18);
        chatLog.setBackground(chatBg);
        chatScroll.addView(chatLog);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(-1, 0, 1.25f);
        scrollParams.topMargin = 8;
        scrollParams.bottomMargin = 10;
        root.addView(chatScroll, scrollParams);

        LinearLayout inputRow = new LinearLayout(this);
        inputRow.setGravity(Gravity.CENTER_VERTICAL);
        inputRow.setOrientation(LinearLayout.HORIZONTAL);
        messageInput = new EditText(this);
        messageInput.setSingleLine(false);
        messageInput.setMinLines(1);
        messageInput.setMaxLines(2);
        messageInput.setTextSize(14);
        messageInput.setHint("Ask Nimra anything...");
        messageInput.setTextColor(0xFFFFFFFF);
        messageInput.setHintTextColor(0xFF8995C1);
        messageInput.setPadding(14, 8, 14, 8);
        messageInput.setBackground(tint(0xFF202A4C, 22));
        inputRow.addView(messageInput, new LinearLayout.LayoutParams(0, 52, 1f));

        Button send = new Button(this);
        send.setText("➤");
        send.setTextSize(19);
        send.setTextColor(0xFFFFFFFF);
        send.setBackground(tint(0xFF5268E8, 18));
        LinearLayout.LayoutParams sendParams = new LinearLayout.LayoutParams(58, 52);
        sendParams.leftMargin = 8;
        inputRow.addView(send, sendParams);
        send.setOnClickListener(v -> sendTypedMessage());
        root.addView(inputRow, matchWrap());

        LinearLayout actions = new LinearLayout(this);
        actions.setGravity(Gravity.CENTER);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams actionsParams = matchWrap();
        actionsParams.topMargin = 8;
        root.addView(actions, actionsParams);
        addActionChip(actions, "🎙 SPEAK", v -> listen());
        addActionChip(actions, "📱 CONTROL", v -> showMobileControlHelp());
        addActionChip(actions, "▶ YOUTUBE", v -> openApp("com.google.android.youtube", "YouTube"));
        addActionChip(actions, "WHATSAPP", v -> openApp("com.whatsapp", "WhatsApp"));
        setContentView(root);
    }

    private android.graphics.drawable.GradientDrawable tint(int color, int radius) {
        android.graphics.drawable.GradientDrawable shape = new android.graphics.drawable.GradientDrawable();
        shape.setColor(color);
        shape.setCornerRadius(radius);
        return shape;
    }

    private void addActionChip(LinearLayout parent, String label, View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(label);
        button.setAllCaps(false);
        button.setTextSize(10);
        button.setTextColor(0xFFDCE3FF);
        button.setPadding(3, 0, 3, 0);
        button.setBackground(tint(0xFF252E55, 16));
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, 44, 1f);
        params.setMargins(2, 0, 2, 0);
        parent.addView(button, params);
        button.setOnClickListener(listener);
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    private void addButton(LinearLayout root, String label, View.OnClickListener listener) {
        Button button = new Button(this);
        button.setText(label);
        button.setOnClickListener(listener);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.topMargin = 6;
        root.addView(button, params);
    }

    private void startWakeWordFeature() {
        if (android.os.Build.VERSION.SDK_INT >= 23 && checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, WAKE_PERMISSION_REQUEST);
            return;
        }
        try {
            Intent service = new Intent(this, NimraWakeService.class);
            if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(service);
            else startService(service);
            Toast.makeText(this, "Wake word ON — ab “Nimra” bol kar command dein", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            append("Nimra", "Wake word start nahi ho saka. Microphone permission aur settings check karein.");
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == WAKE_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) startWakeWordFeature();
            else append("Nimra", "Wake word ke liye microphone permission zaroori hai.");
        }
    }

    private void listen() {
        Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
        intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ur-PK");
        intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Nimra ko command dein");
        try {
            startActivityForResult(intent, SPEECH_REQUEST);
        } catch (ActivityNotFoundException e) {
            append("Nimra", "Is mobile mein speech recognition service available nahi hai.");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == SPEECH_REQUEST && resultCode == RESULT_OK && data != null) {
            ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results != null && !results.isEmpty()) handleCommand(results.get(0));
        }
    }

    private void handleCommand(String spoken) {
        String command = spoken.toLowerCase(Locale.ROOT);
        append("You", spoken);

        if (command.contains("screen par kya hai") || command.contains("screen par kya likha hai")
                || command.contains("read screen") || command.contains("what is on my screen")
                || command.contains("screen samjhao")) {
            if (!NimraAccessibilityService.isEnabled()) {
                append("Nimra", "Screen ka text parhne ke liye pehle Mobile Control enable karein.");
                return;
            }
            String visibleText = NimraAccessibilityService.readActiveScreenText();
            if (visibleText.isEmpty()) {
                append("Nimra", "Is screen se readable text nahi mil saka.");
                return;
            }
            sendToNimra("User ne current screen ka matlab poocha hai. Neeche sirf screen par nazar aane wala text hai. Isay Roman Urdu mein samjhao aur koi action khud se perform na karo.\\nSCREEN TEXT: " + visibleText);
            return;
        }

        if (command.contains("show installed apps") || command.contains("show apps")
                || command.contains("installed apps") || command.contains("apps dikhao")
                || command.contains("mere apps dikhao") || command.contains("app list")) {
            showInstalledApps();
            return;
        }

        if (tryAccessibilityCommand(command)) return;

        if (command.contains("camera") || command.contains("کیمرا")) {
            openCamera();
            return;
        }
        if (command.contains("settings") || command.contains("setting")) {
            openSettings();
            return;
        }

        if (tryOpenInstalledApp(command)) return;
        sendToNimra(spoken);
    }

    private boolean tryAccessibilityCommand(String spokenCommand) {
        String command = spokenCommand.trim();
        if (command.startsWith("nimra ")) command = command.substring(6).trim();
        String lower = command.toLowerCase(Locale.ROOT);
        boolean supported = lower.equals("back") || lower.equals("go back")
                || lower.equals("peeche jao") || lower.equals("wapis jao")
                || lower.equals("home") || lower.equals("go home")
                || lower.equals("home par jao") || lower.equals("ghar jao")
                || lower.equals("scroll down") || lower.equals("scroll up")
                || lower.equals("neeche scroll karo") || lower.equals("upar scroll karo")
                || lower.equals("neeche jao") || lower.equals("upar jao")
                || lower.startsWith("tap ") || lower.startsWith("click ")
                || lower.startsWith("click karo ") || lower.startsWith("dabao ")
                || lower.startsWith("long press ") || lower.startsWith("press and hold ")
                || lower.startsWith("der tak dabao ")
                || lower.equals("clear text") || lower.equals("clear field")
                || lower.equals("text saaf karo") || lower.equals("field saaf karo")
                || lower.equals("likha hua mita do")
                || lower.startsWith("replace text with ") || lower.startsWith("text replace karo ")
                || lower.startsWith("type ") || lower.startsWith("likho ")
                || lower.startsWith("ye likho ");
        if (!supported) return false;
        if (NimraAccessibilityService.runCommand(command)) {
            append("Nimra", "Command perform kar diya.");
        } else if (!NimraAccessibilityService.isEnabled()) {
            append("Nimra", "Pehle 'Enable Nimra Mobile Control' dabayein aur Android Accessibility settings mein Nimra enable karein.");
        } else {
            append("Nimra", "Ye control is screen par available nahi mila. App ki screen ya command check karein.");
        }
        return true;
    }

    private void showMobileControlHelp() {
        boolean enabled = NimraAccessibilityService.isEnabled();
        String message = enabled
                ? "Nimra Mobile Control ON hai. Aap Back, Home, scroll, tap aur type commands use kar sakte hain."
                : "Nimra Mobile Control abhi OFF hai. Android security ki wajah se Nimra khud Accessibility permission ON nahi kar sakti.\n\n"
                  + "1. App Info kholein.\n"
                  + "2. Upar 3 dots (⋮) dabayein.\n"
                  + "3. Agar 'Allow restricted settings' aaye to allow karein.\n"
                  + "4. Settings > Accessibility > Downloaded/Installed apps > Nimra mein ja kar ON karein.\n\n"
                  + "Agar 'Allow restricted settings' ka option nahi aaye, apne phone ke Accessibility settings mein Nimra ka status check karein.";
        new AlertDialog.Builder(this)
                .setTitle(enabled ? "Mobile Control: ON" : "Mobile Control: OFF")
                .setMessage(message)
                .setPositiveButton("Open App Info", (dialog, which) -> {
                    try {
                        Intent intent = new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
                        intent.setData(android.net.Uri.parse("package:" + getPackageName()));
                        startActivity(intent);
                    } catch (Exception e) {
                        append("Nimra", "App Info open nahi ho saka.");
                    }
                })
                .setNeutralButton("Accessibility Settings", (dialog, which) -> openAccessibilitySettings())
                .setNegativeButton("Close", null)
                .show();
    }

    private void openAccessibilitySettings() {
        try {
            startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS));
        } catch (Exception e) {
            append("Nimra", "Accessibility settings open nahi ho sakin.");
        }
    }

    private boolean tryOpenInstalledApp(String spokenCommand) {
        String raw = spokenCommand == null ? "" : spokenCommand.toLowerCase(Locale.ROOT);
        // Recognize common Urdu voice commands before sending anything to AI chat.
        if (raw.contains("واٹس ایپ") || raw.contains("واٹسایپ") || raw.contains("واٹس اپ")) {
            openApp("com.whatsapp", "WhatsApp"); return true;
        }
        if (raw.contains("انسٹاگرام")) { openApp("com.instagram.android", "Instagram"); return true; }
        if (raw.contains("فیس بک")) { openApp("com.facebook.katana", "Facebook"); return true; }
        if (raw.contains("یوٹیوب")) { openApp("com.google.android.youtube", "YouTube"); return true; }
        if (raw.contains("ٹک ٹاک") || raw.contains("ٹک ٹک")) { openApp("com.zhiliaoapp.musically", "TikTok"); return true; }
        if (raw.contains("کروم")) { openApp("com.android.chrome", "Chrome"); return true; }
        String cleaned = Normalizer.normalize(spokenCommand, Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N} ]", " ")
                .replaceAll("\\b(nimra|please|open|kholo|khol|do|chalao|start|launch|app)\\b", " ")
                .replaceAll("\\s+", " ")
                .trim();
        if (cleaned.isEmpty()) return false;

        Intent launcherIntent = new Intent(Intent.ACTION_MAIN);
        launcherIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        PackageManager pm = getPackageManager();
        java.util.List<ResolveInfo> launchables = pm.queryIntentActivities(
                launcherIntent, PackageManager.MATCH_DEFAULT_ONLY);

        ResolveInfo best = null;
        int bestScore = 0;
        for (ResolveInfo info : launchables) {
            if (info.activityInfo == null ||
                    getPackageName().equals(info.activityInfo.packageName)) continue;
            String label = info.loadLabel(pm).toString().toLowerCase(Locale.ROOT).trim();
            String normalizedLabel = Normalizer.normalize(label, Normalizer.Form.NFKC);
            int score = 0;
            if (cleaned.equals(normalizedLabel)) score = 100;
            else if (normalizedLabel.contains(cleaned)) score = 80;
            else if (cleaned.contains(normalizedLabel) && normalizedLabel.length() > 2) score = 60;
            if (score > bestScore) {
                bestScore = score;
                best = info;
            }
        }

        // Common voice-recognition aliases for popular app labels.
        if (best == null) {
            String alias = cleaned;
            if (alias.contains("facebook") || alias.equals("fb")) alias = "facebook";
            else if (alias.contains("instagram") || alias.equals("insta")) alias = "instagram";
            else if (alias.contains("tiktok") || alias.contains("tik tok")) alias = "tiktok";
            else if (alias.contains("chrome")) alias = "chrome";
            else if (alias.contains("youtube")) alias = "youtube";
            else if (alias.contains("whatsapp") || alias.contains("what's app")) alias = "whatsapp";
            if (!alias.equals(cleaned)) {
                for (ResolveInfo info : launchables) {
                    if (info.activityInfo == null ||
                            getPackageName().equals(info.activityInfo.packageName)) continue;
                    String label = info.loadLabel(pm).toString().toLowerCase(Locale.ROOT);
                    if (label.contains(alias)) {
                        best = info;
                        break;
                    }
                }
            }
        }

        if (best == null) return false;
        Intent launch = new Intent(Intent.ACTION_MAIN);
        launch.addCategory(Intent.CATEGORY_LAUNCHER);
        launch.setClassName(best.activityInfo.packageName, best.activityInfo.name);
        try {
            startActivity(launch);
            return true;
        } catch (ActivityNotFoundException | SecurityException e) {
            append("Nimra", "Ye app open nahi ho saki. Android ne launch block kar diya.");
            return true;
        }
    }

    private void sendTypedMessage() {
        String message = messageInput.getText().toString().trim();
        if (message.isEmpty()) return;
        messageInput.setText("");
        // Route typed commands through the same command handler as voice input.
        handleCommand(message);
    }

    private void sendToNimra(String message) {
        try {
            history.put(new JSONObject().put("role", "user").put("content", message));
        } catch (Exception ignored) { }
        append("Nimra", "Soch rahi hoon...");
        network.execute(() -> {
            HttpURLConnection connection = null;
            try {
                JSONObject payload = new JSONObject();
                JSONArray recent = new JSONArray();
                int start = Math.max(0, history.length() - 12);
                for (int i = start; i < history.length(); i++) recent.put(history.getJSONObject(i));
                payload.put("messages", recent);

                connection = (HttpURLConnection) new URL(CHAT_URL).openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(15000);
                connection.setReadTimeout(30000);
                connection.setDoOutput(true);
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                byte[] body = payload.toString().getBytes(StandardCharsets.UTF_8);
                try (OutputStream output = connection.getOutputStream()) { output.write(body); }

                int code = connection.getResponseCode();
                InputStream stream = (code >= 200 && code < 300) ? connection.getInputStream() : connection.getErrorStream();
                StringBuilder responseText = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) responseText.append(line);
                }
                if (code < 200 || code >= 300) throw new Exception("Server error " + code);
                JSONObject response = new JSONObject(responseText.toString());
                String reply = response.optString("reply", "").trim();
                if (reply.isEmpty()) throw new Exception("Empty reply");
                history.put(new JSONObject().put("role", "assistant").put("content", reply));
                runOnUiThread(() -> {
                    replaceThinking(reply);
                    if (tts != null) tts.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "nimra-ai-reply");
                });
            } catch (Exception e) {
                runOnUiThread(() -> replaceThinking("Nimra AI se rabta nahi ho saka. Internet check karke dobara try karein."));
            } finally {
                if (connection != null) connection.disconnect();
            }
        });
    }

    private void append(String speaker, String message) {
        chatLog.append("\n" + speaker + ": " + message + "\n");
        chatScroll.post(() -> chatScroll.fullScroll(View.FOCUS_DOWN));
    }

    private void replaceThinking(String reply) {
        String current = chatLog.getText().toString();
        int index = current.lastIndexOf("Nimra: Soch rahi hoon...");
        if (index >= 0) chatLog.setText(current.substring(0, index) + "Nimra: " + reply + "\n");
        else append("Nimra", reply);
        chatScroll.post(() -> chatScroll.fullScroll(View.FOCUS_DOWN));
    }

    private void showInstalledApps() {
        Intent launcherIntent = new Intent(Intent.ACTION_MAIN);
        launcherIntent.addCategory(Intent.CATEGORY_LAUNCHER);
        PackageManager pm = getPackageManager();
        java.util.List<ResolveInfo> apps = new ArrayList<>(pm.queryIntentActivities(
                launcherIntent, PackageManager.MATCH_DEFAULT_ONLY));
        apps.removeIf(info -> info.activityInfo == null
                || getPackageName().equals(info.activityInfo.packageName));
        apps.sort((a, b) -> a.loadLabel(pm).toString().compareToIgnoreCase(
                b.loadLabel(pm).toString()));

        if (apps.isEmpty()) {
            append("Nimra", "Koi launchable installed app nahi mili.");
            return;
        }

        LinearLayout appList = new LinearLayout(this);
        appList.setOrientation(LinearLayout.VERTICAL);
        appList.setPadding(18, 8, 18, 8);
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(false);
        scroll.addView(appList);

        for (ResolveInfo info : apps) {
            String appName = info.loadLabel(pm).toString();
            Button openButton = new Button(this);
            openButton.setAllCaps(false);
            openButton.setText(appName + "     •     OPEN");
            openButton.setTextSize(15);
            openButton.setGravity(Gravity.CENTER_VERTICAL);
            openButton.setPadding(18, 8, 18, 8);
            LinearLayout.LayoutParams rowParams = new LinearLayout.LayoutParams(-1, -2);
            rowParams.setMargins(0, 4, 0, 4);
            appList.addView(openButton, rowParams);
            openButton.setOnClickListener(v -> launchSelectedApp(info, appName));
        }

        new AlertDialog.Builder(this)
                .setTitle("Select an app to open")
                .setView(scroll)
                .setNegativeButton("Close", null)
                .show();
    }

    private void launchSelectedApp(ResolveInfo selected, String appName) {
        if (selected == null || selected.activityInfo == null) {
            append("Nimra", "App ki details nahi mil sakin.");
            return;
        }
        Intent launch = new Intent(Intent.ACTION_MAIN);
        launch.addCategory(Intent.CATEGORY_LAUNCHER);
        launch.setClassName(selected.activityInfo.packageName, selected.activityInfo.name);
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            startActivity(launch);
        } catch (ActivityNotFoundException | SecurityException e) {
            append("Nimra", appName + " open nahi ho saki. Android ne launch block kar diya.");
        }
    }

    private void openApp(String packageName, String appName) {
        Intent launch = getPackageManager().getLaunchIntentForPackage(packageName);
        if (launch == null && packageName.equals("com.whatsapp")) {
            launch = getPackageManager().getLaunchIntentForPackage("com.whatsapp.w4b");
        }
        if (launch != null) startActivity(launch);
        else append("Nimra", appName + " installed nahi hai ya launch available nahi.");
    }

    private void openCamera() {
        try {
            startActivity(new Intent("android.media.action.IMAGE_CAPTURE"));
        } catch (ActivityNotFoundException e) {
            append("Nimra", "Camera app launch nahi ho saki.");
        }
    }

    private void openSettings() {
        startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));
    }

    @Override
    protected void onDestroy() {
        network.shutdownNow();
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }
}
