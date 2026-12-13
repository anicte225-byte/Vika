package com.mika.assistant;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

/** Screen control: home, back, scroll, button dabana. */
public class MikaControlService extends AccessibilityService {
    static MikaControlService instance;

    @Override protected void onServiceConnected() { instance = this; }
    @Override public void onDestroy() { instance = null; super.onDestroy(); }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }

    boolean tap(String label) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        for (AccessibilityNodeInfo n : root.findAccessibilityNodeInfosByText(label)) {
            for (AccessibilityNodeInfo c = n; c != null; c = c.getParent())
                if (c.isClickable()) return c.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        }
        return false;
    }

    boolean scroll(boolean down) {
        return scroll(getRootInActiveWindow(), down
                ? AccessibilityNodeInfo.ACTION_SCROLL_FORWARD : AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD);
    }

    private boolean scroll(AccessibilityNodeInfo n, int action) {
        if (n == null) return false;
        if (n.isScrollable() && n.performAction(action)) return true;
        for (int i = 0; i < n.getChildCount(); i++)
            if (scroll(n.getChild(i), action)) return true;
        return false;
    }
}
