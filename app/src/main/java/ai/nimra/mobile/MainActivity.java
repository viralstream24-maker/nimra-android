package ai.nimra.mobile;

import android.app.Activity;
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
        root.setPadding(22, 28, 22, 18);
        root.setBackgroundColor(0xFF10152B);

        TextView title = new TextView(this);
        title.setText("NIMRA");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(30);
        title.setGravity(Gravity.CENTER);
        root.addView(title, matchWrap());

        TextView subtitle = new TextView(this);
        subtitle.setText("Your personal AI assistant");
        subtitle.setTextColor(0xFFB8BCEB);
        subtitle.setTextSize(14);
        subtitle.setGravity(Gravity.CENTER);
        root.addView(subtitle, matchWrap());

        Button menuButton = new Button(this);
        menuButton.setText("☰ Menu");
        menuButton.setOnClickListener(v -> {
            android.widget.PopupMenu popup = new android.widget.PopupMenu(this, menuButton);
            popup.getMenu().add("Update Nimra").setOnMenuItemClickListener(item -> {
                NimraUpdater.checkAndUpdate(this);
                return true;
            });
            popup.show();
        });
        root.addView(menuButton, matchWrap());

        chatScroll = new ScrollView(this);
        chatLog = new TextView(this);
        chatLog.setText("Nimra: Assalam-o-Alaikum! Main Nimra hoon. Aap mujh se Roman Urdu, Urdu ya English mein baat kar sakte hain.\n");
        chatLog.setTextColor(0xFFFFFFFF);
        chatLog.setTextSize(16);
        chatLog.setPadding(8, 18, 8, 18);
        chatScroll.addView(chatLog);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(-1, 0, 1f);
        scrollParams.topMargin = 14;
        root.addView(chatScroll, scrollParams);

        messageInput = new EditText(this);
        messageInput.setSingleLine(false);
        messageInput.setMinLines(1);
        messageInput.setMaxLines(3);
        messageInput.setHint("Nimra ko message likhein...");
        messageInput.setTextColor(0xFFFFFFFF);
        messageInput.setHintTextColor(0xFFB8BCEB);
        root.addView(messageInput, matchWrap());

        addButton(root, "Send message", v -> sendTypedMessage());
        addButton(root, "🎙 Speak to Nimra", v -> listen());
        addButton(root, "Enable Nimra Mobile Control", v -> openAccessibilitySettings());
        addButton(root, "Open YouTube", v -> openApp("com.google.android.youtube", "YouTube"));
        addButton(root, "Open WhatsApp", v -> openApp("com.whatsapp", "WhatsApp"));
        addButton(root, "Open Camera", v -> openCamera());
        addButton(root, "Open Phone Settings", v -> openSettings());
        setContentView(root);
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

    private void openAccessibilitySettings() {
        try {
            startActivity(new Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS));
        } catch (Exception e) {
            append("Nimra", "Accessibility settings open nahi ho sakin.");
        }
    }

    private boolean tryOpenInstalledApp(String spokenCommand) {
        String cleaned = Normalizer.normalize(spokenCommand, Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT)
                .replace("nimra", " ")
                .replace("please", " ")
                .replace("open", " ")
                .replace("kholo", " ")
                .replace("khol do", " ")
                .replace("chalao", " ")
                .replace("start", " ")
                .replace("launch", " ")
                .replace("app", " ")
                .replace(" kholo", " ")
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
        append("You", message);
        sendToNimra(message);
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
