package net.donila.friend.okno;

import java.util.Locale;
import java.util.regex.Pattern;
import net.donila.friend.talk.Язык;

/** Localizes the status displayed by H, including numeric progress without changing the packet. */
public final class WindowStatusText {
    private static final Pattern WOOD = Pattern.compile("^(Рубит |Помогает, )([0-9]+(?:/[0-9]+)?)(?:, на столбе ([0-9]+))?$");

    private WindowStatusText() {}

    public static String translate(String status) {
        if (status == null || status.isEmpty()) return status;
        if (status.startsWith("mcfriend.status.")) return Язык.ui(status);
        if (!Язык.английский()) return status;
        var match = WOOD.matcher(status);
        if (!match.matches()) return Язык.т(status);
        String template = "Рубит ".equals(match.group(1)) ? "mcfriend.text.chopping_wood_s" : "mcfriend.text.helping_s";
        String result = String.format(Locale.ROOT, Язык.ui(template), match.group(2));
        if (match.group(3) != null) {
            result += String.format(Locale.ROOT, Язык.ui("mcfriend.text.on_a_pillar_s"), match.group(3));
        }
        return result;
    }
}
