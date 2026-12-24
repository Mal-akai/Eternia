package eternia.progress;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;

/** Mastery rules and saving, without a running game. */
public final class MasteryTest {
    public static void main(String[] args) throws Exception {
        for (int cd : new int[]{0, 60, 80, 300, 1200, 6000}) for (boolean fight : new boolean[]{false, true}) {
            int other = MasteryRules.gain(cd, false, fight), human = MasteryRules.gain(cd, true, fight);
            assert other > 0 && human == 2 * other : cd;
            assert MasteryRules.gain(cd, true, true) > MasteryRules.gain(cd, true, false);
        }
        assert MasteryRules.gain(60, false, false) == 2 && MasteryRules.gain(1200, false, false) == 14 && MasteryRules.gain(6000, false, false) == 24;

        assert MasteryRules.rank(0) == 0 && MasteryRules.rank(199) == 0 && MasteryRules.rank(200) == 1
            && MasteryRules.rank(999) == 3 && MasteryRules.rank(1000) == 4;
        assert !MasteryRules.evolved(999) && MasteryRules.evolved(1000);
        assert MasteryRules.cost(20, 0) == 20 && MasteryRules.cost(20, 200) == 19 && MasteryRules.cost(20, 1000) == 16;
        assert MasteryRules.cost(0, 1000) == 0 && MasteryRules.cost(1, 1000) == 1;
        assert MasteryRules.cooldown(100, 0) == 100 && MasteryRules.cooldown(100, 700) == 85 && MasteryRules.cooldown(100, 1000) == 70;
        for (int m = 1; m <= MasteryRules.MAX; m++)
            assert MasteryRules.cost(80, m) <= MasteryRules.cost(80, m - 1) && MasteryRules.cooldown(800, m) <= MasteryRules.cooldown(800, m - 1);

        var journal = new CompoundTag();
        assert MasteryRules.get(journal, "dash") == 0 && MasteryRules.all(journal).isEmpty();   // an old save has no mastery
        MasteryRules.set(journal, "dash", 437);
        MasteryRules.set(journal, "wish_spicy", 5000);   // never past full
        var bytes = new ByteArrayOutputStream();
        NbtIo.write(journal, new DataOutputStream(bytes));
        var loaded = NbtIo.read(new DataInputStream(new ByteArrayInputStream(bytes.toByteArray())));
        assert MasteryRules.get(loaded, "dash") == 437 && MasteryRules.get(loaded, "wish_spicy") == 1000;
        assert MasteryRules.all(loaded).size() == 2;
        System.out.println("Mastery rules and saving passed");
    }
}
