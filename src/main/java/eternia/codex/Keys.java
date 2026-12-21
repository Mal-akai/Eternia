package eternia.codex;

import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

/** Client only: the single "Eternia" key category every Eternia key belongs to. */
public final class Keys {
    private Keys() {}
    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("eternia", "main"));
}
