package eternia.dragonkind;

import java.util.AbstractList;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;

/** Lets tooltip code written for the old list-based hook feed 26.3's consumer-based hook unchanged. */
final class Lines extends AbstractList<Component> {
    private final Consumer<Component> out;
    private int size;
    Lines(Consumer<Component> out) { this.out = out; }
    @Override public boolean add(Component c) { out.accept(c); size++; return true; }
    @Override public Component get(int i) { throw new UnsupportedOperationException("tooltip lines are write-only"); }
    @Override public int size() { return size; }
}
