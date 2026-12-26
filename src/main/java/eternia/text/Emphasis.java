package eternia.text;

import java.util.regex.Pattern;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/**
 * Makes what matters stand out for players who only skim (GOD/Noxys, 26 Dec 2026): "bold and highlight important info."
 * Write <code>**key fact**</code>, <code>{+good news}</code> and <code>{-bad news}</code>; all three come out bold, each
 * in its own color. Amounts such as "12 damage" or "+5%" are picked out by themselves.
 */
public enum Emphasis {
    /** For chat and other dark backgrounds. */
    CHAT(0xffce71, 0x6fe08a, 0xff7a6b),
    /** For the White Room's pale panel. */
    PAPER(0x8a4b00, 0x0b6b2e, 0xa81f1f);

    private static final Pattern MARK = Pattern.compile("\\*\\*(?<key>.+?)\\*\\*|\\{\\+(?<good>[^}]+)}|\\{-(?<bad>[^}]+)}"
        + "|(?<amount>(?<![\\w.,])[+-]?\\d[\\d.,]*(?<![.,])(?:%|x\\b|s\\b)?(?: (?:Stamina|Mana|Tao|seconds?|minutes?|blocks?|damage|hearts?|armou?r|accuracy|dodge|crit|speed)\\b)?)",
        Pattern.CASE_INSENSITIVE);
    private final int key, good, bad;
    Emphasis(int key, int good, int bad) { this.key = key; this.good = good; this.bad = bad; }

    public MutableComponent of(String text) {
        var out = Component.empty();
        var m = MARK.matcher(text);
        int at = 0;
        while (m.find()) {
            if (m.start() > at) out.append(text.substring(at, m.start()));
            String good = m.group("good"), bad = m.group("bad"), fact = m.group("key") != null ? m.group("key") : m.group("amount");
            out.append(Component.literal(good != null ? good : bad != null ? bad : fact)
                .withStyle(Style.EMPTY.withBold(true).withColor(good != null ? this.good : bad != null ? this.bad : key)));
            at = m.end();
        }
        return out.append(text.substring(at));
    }
}
