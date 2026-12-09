package ai.nimra.mobile;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.graphics.Rect;
import android.os.Bundle;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.List;
import java.util.Locale;

public class NimraAccessibilityService extends AccessibilityService {
    private static volatile NimraAccessibilityService instance;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
        AccessibilityServiceInfo info = getServiceInfo();
        if (info != null) {
            info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED
                    | AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED;
            info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC;
            info.flags |= AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
                    | AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS;
            setServiceInfo(info);
        }
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) { }

    @Override
    public void onInterrupt() { }

    @Override
    public void onDestroy() {
        if (instance == this) instance = null;
        super.onDestroy();
    }

    public static boolean isEnabled() {
        return instance != null;
    }

    // Commands are accepted only after the user manually enables Nimra in Android Accessibility settings.
    public static boolean runCommand(String command) {
        NimraAccessibilityService service = instance;
        return service != null && service.execute(command == null ? "" : command.trim());
    }

    private boolean execute(String command) {
        String lower = command.toLowerCase(Locale.ROOT);
        if (lower.equals("back") || lower.equals("go back")) {
            return performGlobalAction(GLOBAL_ACTION_BACK);
        }
        if (lower.equals("home") || lower.equals("go home")) {
            return performGlobalAction(GLOBAL_ACTION_HOME);
        }
        if (lower.equals("scroll down")) return scroll(false);
        if (lower.equals("scroll up")) return scroll(true);

        if (lower.startsWith("tap ") || lower.startsWith("click ")) {
            String target = command.substring(command.indexOf(' ') + 1).trim();
            return tapText(target);
        }
        if (lower.startsWith("type ")) {
            String value = command.substring(5).trim();
            return typeText(value);
        }
        return false;
    }

    private boolean tapText(String target) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || target.isEmpty()) return false;
        List<AccessibilityNodeInfo> matches = root.findAccessibilityNodeInfosByText(target);
        if (matches == null) return false;
        for (AccessibilityNodeInfo match : matches) {
            AccessibilityNodeInfo node = match;
            while (node != null) {
                if (node.isClickable() && node.isEnabled()) {
                    boolean done = node.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                    if (done) return true;
                }
                node = node.getParent();
            }
        }
        return false;
    }

    private boolean typeText(String value) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || value.isEmpty()) return false;
        AccessibilityNodeInfo field = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (field == null || !field.isEditable()) return false;
        Bundle args = new Bundle();
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value);
        return field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
    }

    private boolean scroll(boolean up) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        return root != null && scrollNode(root, up);
    }

    private boolean scrollNode(AccessibilityNodeInfo node, boolean up) {
        if (node.isScrollable()) {
            return node.performAction(up
                    ? AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
                    : AccessibilityNodeInfo.ACTION_SCROLL_FORWARD);
        }
        for (int i = 0; i < node.getChildCount(); i++) {
            AccessibilityNodeInfo child = node.getChild(i);
            if (child != null && scrollNode(child, up)) return true;
        }
        return false;
    }
}
