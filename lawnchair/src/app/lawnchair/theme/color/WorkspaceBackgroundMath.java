package app.lawnchair.theme.color;

/** Platform-independent ARGB math shared by rendering and foreground contrast. */
public final class WorkspaceBackgroundMath {
    private WorkspaceBackgroundMath() {}

    public static int withOpacity(int color, float opacity) {
        float factor = Float.isNaN(opacity) || Float.isInfinite(opacity)
                ? 1f : Math.max(0f, Math.min(1f, opacity));
        int alpha = Math.round((color >>> 24) * factor);
        return (color & 0x00ffffff) | (alpha << 24);
    }

    public static int pureThemeColor(boolean isDark) {
        return isDark ? 0xff000000 : 0xffffffff;
    }

    public static boolean isPureThemeColor(int color) {
        return color == 0xff000000 || color == 0xffffffff;
    }

    /** Keep pure opaque canvases behind All Apps; other backgrounds retain their fade. */
    public static float transitionProgressForState(int color, boolean homeState,
            boolean allAppsState) {
        return homeState || (allAppsState && isPureThemeColor(color)) ? 1f : 0f;
    }

    private static boolean isVisiblePureScrim(int color) {
        return (color >>> 24) != 0 && isPureThemeColor(color | 0xff000000);
    }

    /** A transparent endpoint has no visible RGB; do not interpolate it into a pure scrim. */
    public static boolean isPureScrimFade(int start, int end) {
        return ((start >>> 24) == 0 && isVisiblePureScrim(end))
                || ((end >>> 24) == 0 && isVisiblePureScrim(start));
    }

    /** Fade only alpha, preserving pure black/white at every intermediate frame. */
    public static int interpolatePureScrimFade(int start, int end, float fraction) {
        if (fraction <= 0f) return start;
        if (fraction >= 1f) return end;
        return (start >>> 24) == 0 ? withOpacity(end, fraction)
                : withOpacity(start, 1f - fraction);
    }

    /** Contrast against the representative wallpaper color, not individual wallpaper pixels. */
    public static boolean prefersDarkText(int overlay, int wallpaper, boolean originalDarkText) {
        int alpha = overlay >>> 24;
        if (alpha == 0) return originalDarkText;
        double a = alpha / 255.0;
        double luminance = 0.2126 * linear(blend(overlay, wallpaper, 16, a))
                + 0.7152 * linear(blend(overlay, wallpaper, 8, a))
                + 0.0722 * linear(blend(overlay, wallpaper, 0, a));
        // Point at which black and white have equal WCAG contrast.
        return luminance > Math.sqrt(0.0525) - 0.05;
    }

    private static int blend(int overlay, int wallpaper, int shift, double alpha) {
        return (int) Math.round(((overlay >>> shift) & 255) * alpha
                + ((wallpaper >>> shift) & 255) * (1.0 - alpha));
    }

    private static double linear(int channel) {
        double v = channel / 255.0;
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }
}
