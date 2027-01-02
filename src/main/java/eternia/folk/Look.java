package eternia.folk;

import net.minecraft.util.RandomSource;

/** What someone looks like, packed into one number: skin, hair, eyes, beard, clothes and their colour, long ears, and the badge of a Great House. */
public record Look(int skin, int hair, int colour, int eyes, int beard, int suit, int dye, boolean ears, int badge) {
    public static final String[] HAIR = {"short", "parted", "long", "tied", "shaggy", "bob", "balding"}, BEARDS = {"", "full", "long", "whiskers"},
        SUITS = {"tunic", "patched", "gown", "aproned", "smith", "healer", "scholar", "guard", "royalguard", "doublet", "ballgown", "merchant", "farmer", "sailor", "hunter", "regal", "clerk", "king", "coat", "robe", "oilcoat", "sash", "riverwatch", "deckhand", "signal", "forgecoat", "rescue", "roadcoat", "waykeeper", "winterwool", "passwatch"};
    /** The badges, by number: 0 is none. Their order is that of the houses in cast.json. */
    public static final String[] BADGES = {"", "bastion", "lantern", "mercy", "hearth", "measure", "arch", "anvil", "horizon"};
    public static final int[] SKINS = {0xffe0c4, 0xf6d0ac, 0xe8b88e, 0xcd966e, 0xa8744e, 0x865a3c, 0x684430, 0x4e3226},
        COLOURS = {0x463022, 0x6a4a2e, 0xbe8c46, 0x28242a, 0x96461f, 0xd8b878, 0x82786e, 0xd8d6d2, 0x5a2a20, 0xe8dcc0},
        EYES = {0x5a3a22, 0x46684a, 0x4a6f9a, 0x6e6a62, 0x7a5a90, 0xa07030},
        DYES = {0xbe6042, 0x6e8a5a, 0x5670a0, 0x965278, 0xc8a054, 0x684a82, 0x4e8a88, 0xa84a46, 0x7a6450, 0xd4cbb4, 0x3e5060, 0xc07a8e, 0x4c6078, 0x3a3c78, 0x3a9c96, 0x23595a};

    /** The colours anybody may turn up in. The last four belong to the houses. */
    private static final int COMMON = 12;

    public int pack() { return skin | hair << 3 | colour << 6 | eyes << 10 | beard << 13 | suit << 15 | dye << 20 | (ears ? 1 << 24 : 0) | badge << 25; }
    public static Look of(int n) {
        return new Look(n & 7, Math.min(n >> 3 & 7, HAIR.length - 1), Math.min(n >> 6 & 15, COLOURS.length - 1), Math.min(n >> 10 & 7, EYES.length - 1), n >> 13 & 3,
            Math.min(n >> 15 & 31, SUITS.length - 1), Math.min(n >> 20 & 15, DYES.length - 1), (n >> 24 & 1) != 0, Math.min(n >> 25 & 15, BADGES.length - 1));
    }
    public static int suit(String name) { return of(SUITS, name); }

    /** From words, as in cast.json: skin, hair, its colour, eyes, beard, clothes and their colour. */
    static Look read(String line, int badge, boolean ears) {
        String[] w = line.split(" ");
        return new Look(Integer.parseInt(w[0]), of(HAIR, w[1]), Integer.parseInt(w[2]), Integer.parseInt(w[3]), w[4].equals("-") ? 0 : of(BEARDS, w[4]), suit(w[5]), Integer.parseInt(w[6]), ears, badge);
    }
    private static int of(String[] all, String name) { for (int i = 0; i < all.length; i++) if (all[i].equals(name)) return i; throw new IllegalArgumentException(name); }

    /** Someone new in these clothes. {@code dye} below zero picks a colour. */
    static Look roll(RandomSource r, String suit, int dye, boolean elf, boolean young, boolean old) {
        boolean beard = !young && !elf && r.nextInt(3) == 0;
        int hair = young ? r.nextInt(6) : beard && r.nextInt(4) == 0 ? 6 : r.nextInt(6);
        int colour = old ? 6 + r.nextInt(2) : elf ? new int[] {2, 5, 7, 9, 3}[r.nextInt(5)] : new int[] {0, 1, 2, 3, 4, 5, 8}[r.nextInt(7)];
        return new Look(elf ? r.nextInt(5) : r.nextInt(8), hair, colour, r.nextInt(6), beard ? 1 + r.nextInt(3) : 0, suit(suit), dye < 0 ? r.nextInt(COMMON) : dye, elf, 0);
    }
}
