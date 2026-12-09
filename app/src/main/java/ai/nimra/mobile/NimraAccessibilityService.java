package ai.nimra.mobile;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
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

    // Read visible UI text only when the user explicitly asks Nimra to describe the current screen.
    public static String readActiveScreenText() {
        NimraAccessibilityService service = instance;
        if (service == null) return "";
        AccessibilityNodeInfo root = service.getRootInActiveWindow();
        if (root == null) return "";
        StringBuilder output = new StringBuilder();
        service.collectVisibleText(root, output);
        return output.toString().trim();
    }

    private void collectVisibleText(AccessibilityNodeInfo node, StringBuilder output) {
        if (node == null || output.length() >= 6000) return;
        CharSequence text = node.getText();
        CharSequence description = node.getContentDescription();
        if (text != null && text.length() > 0) {
            appendScreenText(output, text.toString());
        } else if (description != null && description.length() > 0) {
            appendScreenText(output, description.toString());
        }
        for (int i = 0; i < node.getChildCount() && output.length() < 6000; i++) {
            collectVisibleText(node.getChild(i), output);
        }
    }

    private void appendScreenText(StringBuilder output, String value) {
        String clean = value.replace('\n', ' ').trim();
        if (clean.isEmpty()) return;
        if (output.length() > 0) output.append(" | ");
        output.append(clean);
    }

    // Commands are accepted only after the user manually enables Nimra in Android Accessibility settings.
    public static boolean runCommand(String command) {
        NimraAccessibilityService service = instance;
        return service != null && service.execute(command == null ? "" : command.trim());
    }

    private boolean execute(String command) {
        String lower = command.toLowerCase(Locale.ROOT).trim();
        if (lower.startsWith("nimra ")) lower = lower.substring(6).trim();

        if (lower.equals("back") || lower.equals("go back")
                || lower.equals("peeche jao") || lower.equals("wapis jao")) {
            return performGlobalAction(GLOBAL_ACTION_BACK);
        }
        if (lower.equals("home") || lower.equals("go home")
                || lower.equals("home par jao") || lower.equals("ghar jao")) {
            return performGlobalAction(GLOBAL_ACTION_HOME);
        }
        if (lower.equals("scroll down") || lower.equals("neeche scroll karo")
                || lower.equals("neeche jao")) return scroll(false);
        if (lower.equals("scroll up") || lower.equals("upar scroll karo")
                || lower.equals("upar jao")) return scroll(true);

        String longPressTarget = null;
        if (lower.startsWith("long press ")) longPressTarget = command.substring(11).trim();
        else if (lower.startsWith("press and hold ")) longPressTarget = command.substring(15).trim();
        else if (lower.startsWith("der tak dabao ")) longPressTarget = command.substring(14).trim();
        if (longPressTarget != null) return longPressText(longPressTarget);

        String tapTarget = null;
        if (lower.startsWith("tap ")) tapTarget = command.substring(4).trim();
        else if (lower.startsWith("click ")) tapTarget = command.substring(6).trim();
        else if (lower.startsWith("click karo ")) tapTarget = command.substring(11).trim();
        else if (lower.startsWith("dabao ")) tapTarget = command.substring(6).trim();
        if (tapTarget != null) return tapText(tapTarget);

        if (lower.equals("clear text") || lower.equals("clear field")
                || lower.equals("text saaf karo") || lower.equals("field saaf karo")
                || lower.equals("likha hua mita do")) {
            return setFocusedText("");
        }

        String replacement = null;
        if (lower.startsWith("replace text with ")) replacement = command.substring(18).trim();
        else if (lower.startsWith("text replace karo ")) replacement = command.substring(18).trim();
        if (replacement != null && !replacement.isEmpty()) return setFocusedText(replacement);

        String textValue = null;
        if (lower.startsWith("type ")) textValue = command.substring(5).trim();
        else if (lower.startsWith("likho ")) textValue = command.substring(6).trim();
        else if (lower.startsWith("ye likho ")) textValue = command.substring(9).trim();
        if (textValue != null) return typeText(textValue);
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
                    if (node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true;
                }
                node = node.getParent();
            }
        }
        return false;
    }

    private boolean longPressText(String target) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || target.isEmpty()) return false;
        List<AccessibilityNodeInfo> matches = root.findAccessibilityNodeInfosByText(target);
        if (matches == null) return false;
        for (AccessibilityNodeInfo match : matches) {
            AccessibilityNodeInfo node = match;
            while (node != null) {
                if (node.isLongClickable() && node.isEnabled()) {
                    if (node.performAction(AccessibilityNodeInfo.ACTION_LONG_CLICK)) return true;
                }
                node = node.getParent();
            }
        }
        return false;
    }

    private boolean setFocusedText(String value) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        AccessibilityNodeInfo field = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (field == null || !field.isEditable()) return false;
        Bundle args = new Bundle();
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, value);
        return field.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
    }

    private boolean typeText(String value) {
        if (value.isEmpty()) return false;
        return setFocusedText(value);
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
