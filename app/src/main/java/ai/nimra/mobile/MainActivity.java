package ai.nimra.mobile;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {
    private TextView status;
    private TextToSpeech tts;
    private static final int SPEECH_REQUEST = 101;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        tts = new TextToSpeech(this, result -> {
            if (result == TextToSpeech.SUCCESS) tts.setLanguage(new Locale("ur", "PK"));
        });

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(28, 48, 28, 28);
        root.setBackgroundColor(0xFF10152B);

        TextView title = new TextView(this);
        title.setText("NIMRA");
        title.setTextColor(0xFFFFFFFF);
        title.setTextSize(32);
        title.setGravity(Gravity.CENTER);
        root.addView(title, matchWrap());

        TextView subtitle = new TextView(this);
        subtitle.setText("Your Android voice assistant");
        subtitle.setTextColor(0xFFB8BCEB);
        subtitle.setTextSize(16);
        subtitle.setGravity(Gravity.CENTER);
        root.addView(subtitle, matchWrap());

        status = new TextView(this);
        status.setText("Assalam-o-Alaikum! Main Nimra hoon. Mic button dabayein.");
        status.setTextColor(0xFFFFFFFF);
        status.setTextSize(17);
        status.setPadding(0, 36, 0, 28);
        root.addView(status, matchWrap());

        addButton(root, "🎙 Speak to Nimra", v -> listen());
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
        params.topMargin = 12;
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
            status.setText("Is mobile mein speech recognition service available nahi hai.");
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == SPEECH_REQUEST && resultCode == RESULT_OK && data != null) {
            ArrayList<String> results = data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if (results == null || results.isEmpty()) return;
            String command = results.get(0).toLowerCase(Locale.ROOT);
            status.setText("Aapka command: " + results.get(0));
            handleCommand(command);
        }
    }

    private void handleCommand(String command) {
        if (command.contains("youtube")) {
            openApp("com.google.android.youtube", "YouTube");
        } else if (command.contains("whatsapp") || command.contains("واٹس ایپ")) {
            openApp("com.whatsapp", "WhatsApp");
        } else if (command.contains("camera") || command.contains("کیمرا")) {
            openCamera();
        } else if (command.contains("settings") || command.contains("setting")) {
            openSettings();
        } else {
            say("Abhi main YouTube, WhatsApp, Camera aur Settings ke commands support karti hoon.");
        }
    }

    private void openApp(String packageName, String appName) {
        Intent launch = getPackageManager().getLaunchIntentForPackage(packageName);
        if (launch == null && packageName.equals("com.whatsapp")) {
            launch = getPackageManager().getLaunchIntentForPackage("com.whatsapp.w4b");
        }
        if (launch != null) {
            startActivity(launch);
            status.setText(appName + " open kar rahi hoon.");
        } else {
            say(appName + " installed nahi hai ya launch available nahi.");
        }
    }

    private void openCamera() {
        Intent camera = new Intent("android.media.action.IMAGE_CAPTURE");
        try {
            startActivity(camera);
        } catch (ActivityNotFoundException e) {
            say("Camera app launch nahi ho saki.");
        }
    }

    private void openSettings() {
        startActivity(new Intent(android.provider.Settings.ACTION_SETTINGS));
    }

    private void say(String message) {
        status.setText(message);
        if (tts != null) tts.speak(message, TextToSpeech.QUEUE_FLUSH, null, "nimra-response");
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onDestroy() {
        if (tts != null) tts.shutdown();
        super.onDestroy();
    }
}
