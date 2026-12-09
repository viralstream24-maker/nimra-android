package ai.nimra.mobile;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.*;
import android.speech.*;
import java.util.*;

public class NimraWakeService extends Service {
    private static final String CHANNEL = "nimra_wake";
    private static final int NOTIFICATION_ID = 1701;
    private SpeechRecognizer recognizer;
    private boolean waitingForCommand = false;
    private Handler handler;
    private Runnable commandTimeout;

    @Override public void onCreate() {
        super.onCreate();
        handler = new Handler(Looper.getMainLooper());
        createChannel();
        startForeground(NOTIFICATION_ID, notification("Wake word active — say “Nimra”"));
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            stopSelf();
            return;
        }
        recognizer = SpeechRecognizer.createSpeechRecognizer(this);
        recognizer.setRecognitionListener(new RecognitionListener() {
            @Override public void onReadyForSpeech(Bundle p) { }
            @Override public void onBeginningOfSpeech() { }
            @Override public void onRmsChanged(float rms) { }
            @Override public void onBufferReceived(byte[] b) { }
            @Override public void onEndOfSpeech() { }
            @Override public void onError(int error) { scheduleListen(900); }
            @Override public void onResults(Bundle results) {
                ArrayList<String> heard = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                if (heard != null && !heard.isEmpty()) process(heard.get(0));
                scheduleListen(450);
            }
            @Override public void onPartialResults(Bundle p) { }
            @Override public void onEvent(int type, Bundle p) { }
        });
        scheduleListen(700);
    }

    private void process(String raw) {
        String s = raw == null ? "" : raw.toLowerCase(Locale.ROOT).trim();
        if (!waitingForCommand) {
            if (s.matches(".*\\b(nimra|نمرہ|نمرा)\\b.*")) {
                String remainder = s.replaceFirst(".*?\\b(nimra|نمرہ|نمرा)\\b", " ").trim();
                if (!remainder.isEmpty()) {
                    launchCommand(remainder);
                } else {
                    waitingForCommand = true;
                    updateNotification("Nimra active — ab apni command boliye");
                    if (commandTimeout != null) handler.removeCallbacks(commandTimeout);
                    commandTimeout = () -> {
                        waitingForCommand = false;
                        updateNotification("Wake word active — say “Nimra”");
                    };
                    handler.postDelayed(commandTimeout, 10000);
                }
            }
            return;
        }
        if (commandTimeout != null) handler.removeCallbacks(commandTimeout);
        waitingForCommand = false;
        launchCommand(s);
    }

    private void launchCommand(String rawCommand) {
        String raw = rawCommand == null ? "" : rawCommand.toLowerCase(Locale.ROOT);
        String knownPackage = null;
        String knownName = null;
        if (raw.contains("واٹس ایپ") || raw.contains("واٹسایپ") || raw.contains("واٹس اپ")) {
            knownPackage = "com.whatsapp"; knownName = "WhatsApp";
        } else if (raw.contains("انسٹاگرام")) {
            knownPackage = "com.instagram.android"; knownName = "Instagram";
        } else if (raw.contains("فیس بک")) {
            knownPackage = "com.facebook.katana"; knownName = "Facebook";
        } else if (raw.contains("یوٹیوب")) {
            knownPackage = "com.google.android.youtube"; knownName = "YouTube";
        } else if (raw.contains("ٹک ٹاک") || raw.contains("ٹک ٹک")) {
            knownPackage = "com.zhiliaoapp.musically"; knownName = "TikTok";
        } else if (raw.contains("کروم")) {
            knownPackage = "com.android.chrome"; knownName = "Chrome";
        }
        if (knownPackage != null) {
            Intent knownLaunch = getPackageManager().getLaunchIntentForPackage(knownPackage);
            if (knownLaunch == null && knownPackage.equals("com.whatsapp"))
                knownLaunch = getPackageManager().getLaunchIntentForPackage("com.whatsapp.w4b");
            if (knownLaunch != null) {
                knownLaunch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try { startActivity(knownLaunch); updateNotification("Opening " + knownName); return; }
                catch (Exception ignored) { }
            }
            updateNotification(knownName + " installed nahi ya open nahi ho saka");
            return;
        }
        String command = rawCommand.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N} ]", " ")
                .replaceAll("\\b(nimra|نمرہ|please|open|kholo|khol|do|chalao|start|launch|app)\\b", " ")
                .replaceAll("\\s+", " ").trim();
        if (!command.isEmpty()) {
            boolean opened = launchMatchingApp(command);
            updateNotification(opened ? "Opening " + command : "App not found: " + command);
        } else updateNotification("Wake word active — say “Nimra”");
    }

    private boolean launchMatchingApp(String command) {
        Intent query = new Intent(Intent.ACTION_MAIN);
        query.addCategory(Intent.CATEGORY_LAUNCHER);
        PackageManager pm = getPackageManager();
        List<ResolveInfo> apps = pm.queryIntentActivities(query, PackageManager.MATCH_DEFAULT_ONLY);
        ResolveInfo best = null;
        int bestScore = 0;
        for (ResolveInfo item : apps) {
            if (item.activityInfo == null || getPackageName().equals(item.activityInfo.packageName)) continue;
            String label = item.loadLabel(pm).toString().toLowerCase(Locale.ROOT).trim();
            int score = label.equals(command) ? 100 : label.contains(command) ? 80 :
                    command.contains(label) && label.length() > 2 ? 60 : 0;
            if (score > bestScore) { best = item; bestScore = score; }
        }
        if (best == null) {
            String alias = command.contains("instagram") || command.equals("insta") ? "instagram" :
                    command.contains("facebook") || command.equals("fb") ? "facebook" :
                    command.contains("youtube") ? "youtube" :
                    command.contains("whatsapp") ? "whatsapp" :
                    command.contains("tiktok") || command.contains("tik tok") ? "tiktok" :
                    command.contains("chrome") ? "chrome" : "";
            if (!alias.isEmpty()) for (ResolveInfo item : apps) {
                if (item.activityInfo != null && !getPackageName().equals(item.activityInfo.packageName)
                        && item.loadLabel(pm).toString().toLowerCase(Locale.ROOT).contains(alias)) {
                    best = item; break;
                }
            }
        }
        if (best == null) return false;
        Intent launch = new Intent(Intent.ACTION_MAIN);
        launch.addCategory(Intent.CATEGORY_LAUNCHER);
        launch.setClassName(best.activityInfo.packageName, best.activityInfo.name);
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try { startActivity(launch); return true; }
        catch (Exception e) { return false; }
    }

    private void scheduleListen(long delay) {
        if (handler != null) handler.postDelayed(() -> {
            if (recognizer == null) return;
            try {
                Intent intent = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
                intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ur-PK");
                intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false);
                intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
                recognizer.startListening(intent);
            } catch (Exception e) { scheduleListen(1500); }
        }, delay);
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "Nimra wake word",
                    NotificationManager.IMPORTANCE_LOW);
            channel.setDescription("Shows when Nimra is listening for its wake word.");
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }
    private Notification notification(String text) {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        b.setContentTitle("Nimra voice assistant").setContentText(text)
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setOngoing(true).setCategory(Notification.CATEGORY_SERVICE);
        return b.build();
    }
    private void updateNotification(String text) {
        NotificationManager nm = (NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        nm.notify(NOTIFICATION_ID, notification(text));
    }
    @Override public int onStartCommand(Intent intent, int flags, int startId) { return START_STICKY; }
    @Override public void onDestroy() {
        if (handler != null) handler.removeCallbacksAndMessages(null);
        if (recognizer != null) { recognizer.destroy(); recognizer = null; }
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent) { return null; }
}