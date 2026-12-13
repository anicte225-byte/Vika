package com.mika.assistant;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Bole gaye text ko command me badalta hai. Pure Java, isliye test ho sakta hai. */
public final class Command {
    public enum Type { OPEN, CALL, SMS, WHATSAPP, YOUTUBE, TORCH_ON, TORCH_OFF, VOLUME_UP, VOLUME_DOWN,
        HOME, BACK, RECENTS, NOTIFICATIONS, SCROLL_DOWN, SCROLL_UP, TAP, YES, NO, UNKNOWN }

    public final Type type;
    public final String target, message;

    private Command(Type type, String target, String message) {
        this.type = type; this.target = target; this.message = message;
    }

    private static Matcher match(String regex, String s) {
        Matcher m = Pattern.compile(regex).matcher(s);
        return m.matches() ? m : null;
    }

    private static Command of(Type t) { return new Command(t, "", ""); }

    public static Command parse(String input) {
        String s = input.toLowerCase().replaceAll("[.,!?]", " ").replaceAll("\\s+", " ").trim();
        s = s.replaceFirst("^(hey |ok |okay )?(mika|meeka|mica)\\b ?", "");
        Matcher m;
        if (s.matches("(haan|han|ha|yes|bhej do|kar do|ok)")) return of(Type.YES);
        if (s.matches("(nahi|nahin|no|cancel|mat karo|ruko)")) return of(Type.NO);
        if ((m = match("(.+?) ko (whatsapp|message|msg|sms)( pe| par)?( message| msg)?( karo| kar do| karde| bhejo| bhej do)?( ki| ke| that)? (.+)", s)) != null)
            return new Command(m.group(2).equals("whatsapp") ? Type.WHATSAPP : Type.SMS, m.group(1), m.group(7));
        if ((m = match("(.+?) ko (call|phone)( karo| kar do| lagao| karde)?", s)) != null)
            return new Command(Type.CALL, m.group(1), "");
        if ((m = match("call (.+)", s)) != null) return new Command(Type.CALL, m.group(1), "");
        if ((m = match("youtube (pe|par) (.+?) (chalao|search karo|dikhao|lagao)", s)) != null)
            return new Command(Type.YOUTUBE, m.group(2), "");
        if (s.matches(".*(torch|flashlight).*"))
            return of(s.matches(".*\\b(off|band|bandh)\\b.*") ? Type.TORCH_OFF : Type.TORCH_ON);
        if (s.matches("(volume|awaaz|aawaz) (badhao|up|tez karo)")) return of(Type.VOLUME_UP);
        if (s.matches("(volume|awaaz|aawaz) (kam karo|down|ghatao)")) return of(Type.VOLUME_DOWN);
        if (s.matches("(go )?home( jao| pe jao)?")) return of(Type.HOME);
        if (s.matches("(go )?(back|peeche|piche)( jao)?")) return of(Type.BACK);
        if (s.matches("recent( apps)?( dikhao| kholo)?")) return of(Type.RECENTS);
        if (s.matches("notifications?( dikhao| kholo)?")) return of(Type.NOTIFICATIONS);
        if (s.matches("(scroll down|neeche (jao|scroll karo))")) return of(Type.SCROLL_DOWN);
        if (s.matches("(scroll up|upar (jao|scroll karo))")) return of(Type.SCROLL_UP);
        if ((m = match("(.+?) (pe|par) (click|tap)( karo)?", s)) != null) return new Command(Type.TAP, m.group(1), "");
        if ((m = match("(open|kholo) (.+)", s)) != null) return new Command(Type.OPEN, m.group(2), "");
        if ((m = match("(.+?) (kholo|khol do|kholdo|open karo|open kar do|open|chalu karo)", s)) != null)
            return new Command(Type.OPEN, m.group(1).replaceFirst("^(mera|meri) ", ""), "");
        return new Command(Type.UNKNOWN, s, "");
    }
}
