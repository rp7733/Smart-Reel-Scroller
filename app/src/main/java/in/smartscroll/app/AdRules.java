package in.smartscroll.app;

import java.util.Locale;
import java.util.regex.Pattern;

final class AdRules {
    private static final Pattern COUNTDOWN = Pattern.compile("(?:skip (?:ad )?in|ad ends in|video ad ends in|you can skip (?:this ad )?in|विज्ञापन समाप्त|विज्ञापन स्किप).*");
    static String norm(CharSequence value) { return value == null ? "" : value.toString().trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " "); }
    static boolean explicitSkip(String s) { return s.matches("skip ads?|skip advertisement|skip video ad|skip this ad|close ad|close advertisement|dismiss ad|विज्ञापन छोड़ें|विज्ञापन बंद करें|विज्ञापन स्किप करें|विज्ञापन छोड़ें।"); }
    static boolean marker(String s) { return s.equals("ad") || s.equals("advertisement") || s.equals("video ad") || s.equals("rewarded ad") || s.equals("विज्ञापन") || s.matches("ad [0-9]+ of [0-9]+") || s.matches("ad[ ·:]+[0-9]+:[0-9]{2}") || COUNTDOWN.matcher(s).matches(); }
    static boolean adId(String s) { return s.matches(".*(?:/|:id/)(ad_container|ad_overlay|ad_view|ad_layout|ad_banner|ad_countdown|ad_timer|ad_label|ad_skip_button|ad_close_button|skip_ad_button|close_ad_button|interstitial_ad|rewarded_ad)(?:$|_[0-9]+)"); }
    static boolean closeId(String s) { return s.matches(".*(?:/|:id/)(ad_close_button|close_ad_button|ad_skip_button|skip_ad_button|mraid_close_button)(?:$|_[0-9]+)"); }
    static boolean contextClose(String s) { return s.matches("close|close video|dismiss|skip|continue|continue watching|continue to (?:video|content|app)|resume video|play video|play|x|×|✕|✖|बंद करें|छोड़ें|आगे बढ़ें|जारी रखें"); }
    static boolean unsafe(String s) { return s.matches(".*(?:buy now|purchase|install|download|shop now|learn more|open website|claim reward|pay now|subscribe|sign in|log in|allow|accept|permission).*" ); }
    static boolean sponsored(String s) { return s.matches("sponsored|paid advertisement|प्रायोजित|प्रायोजित विज्ञापन"); }
    static boolean blockedPackage(String p) { return p.isEmpty() || p.equals("in.smartscroll.app") || p.equals("android") || p.startsWith("com.android.systemui") || p.startsWith("com.android.settings") || p.contains("launcher") || p.contains("permissioncontroller") || p.contains("packageinstaller") || p.contains("bank") || p.contains("payment") || p.contains("wallet") || p.contains("phonepe") || p.contains("paytm") || p.contains("google.android.apps.nbu.paisa"); }
}
