package com.projectvoid.botsim;

/**
 * Checks whether the gesture AccessibilityService is enabled / connected.
 * (was AccessibilityUtils)
 */
public abstract class AccessibilityUtils {
    public static boolean a(MainActivity mainActivity) {
        if (BotAccessibilityService.d()) {
            return true;
        }
        android.view.accessibility.AccessibilityManager manager =
                (android.view.accessibility.AccessibilityManager) mainActivity.getSystemService("accessibility");
        android.content.ComponentName component =
                new android.content.ComponentName(mainActivity, BotAccessibilityService.class);
        if (manager != null && manager.isEnabled()) {
            for (android.accessibilityservice.AccessibilityServiceInfo info :
                    manager.getEnabledAccessibilityServiceList(-1)) {
                if (info == null) {
                    continue;
                }
                android.content.pm.ResolveInfo resolveInfo = info.getResolveInfo();
                android.content.pm.ServiceInfo serviceInfo = resolveInfo != null ? resolveInfo.serviceInfo : null;
                if (serviceInfo != null
                        && component.equals(new android.content.ComponentName(serviceInfo.packageName, serviceInfo.name))) {
                    return true;
                }
                String id = info.getId();
                if (id != null && (component.equals(android.content.ComponentName.unflattenFromString(id))
                        || id.equalsIgnoreCase(component.flattenToString())
                        || id.equalsIgnoreCase(component.flattenToShortString()))) {
                    return true;
                }
            }
        }
        String enabled = android.provider.Settings.Secure.getString(
                mainActivity.getContentResolver(), "enabled_accessibility_services");
        if (enabled == null) {
            return false;
        }
        android.text.TextUtils.SimpleStringSplitter splitter = new android.text.TextUtils.SimpleStringSplitter(':');
        splitter.setString(enabled);
        while (splitter.hasNext()) {
            if (component.equals(android.content.ComponentName.unflattenFromString(splitter.next()))) {
                return true;
            }
        }
        return false;
    }
}
