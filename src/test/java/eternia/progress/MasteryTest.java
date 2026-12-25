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

        assert MasteryRules.level(0) == 0 && MasteryRules.level(1) == 1 && MasteryRules.level(99) == 9
            && MasteryRules.level(100) == 10 && MasteryRules.level(999) == 99 && MasteryRules.level(1000) == 100;
        for (int l = 0; l <= MasteryRules.CAP; l++) assert MasteryRules.level(MasteryRules.points(l)) == l : l;
        assert MasteryRules.next(0) == 1 && MasteryRules.next(1) == 10 && MasteryRules.next(99) == 100 && MasteryRules.next(100) == 0;
        assert MasteryRules.milestone(0, 1) && MasteryRules.milestone(9, 11) && !MasteryRules.milestone(10, 24) && MasteryRules.milestone(99, 100);
        assert MasteryRules.power(0) == 0 && MasteryRules.power(50) == 32.5f && MasteryRules.power(100) == 60;
        assert Math.abs(MasteryRules.recharge(100) - 30) < 0.001 && MasteryRules.saving(100) == 20;
        assert MasteryRules.cost(20, 0) == 20 && MasteryRules.cost(20, 25) == 18 && MasteryRules.cost(20, 100) == 16;
        assert MasteryRules.cost(0, 100) == 0 && MasteryRules.cost(1, 100) == 1;
        assert MasteryRules.cooldown(100, 0) == 100 && MasteryRules.cooldown(100, 100) == 70;
        for (int m : MasteryRules.MILESTONES) assert !MasteryRules.buff(m).isEmpty() : m;   // every milestone brings something
        for (int l = 1; l <= MasteryRules.CAP; l++)
            assert MasteryRules.power(l) > MasteryRules.power(l - 1) && MasteryRules.cost(80, l) <= MasteryRules.cost(80, l - 1)
                && MasteryRules.cooldown(800, l) <= MasteryRules.cooldown(800, l - 1);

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
