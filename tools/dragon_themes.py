"""Colours of each Dragonkind element in the layered style. One entry recolours a whole set of armour and weapons.

Every ramp runs from deep shade to glint. Shadows lean cool or purple and highlights lean warm, so tones stay vivid.
"""


def named(letters, ramp):
    return dict(zip(letters, ramp.split(), strict=True))


FIRE_RED = "1a0b16 3b1022 671a28 98282a c8452e f0793f"
IVORY = "3a2c4a 7d6a86 bfaeb4 e6dacb f8f0de fffdf4"
THEMES = {
    "inferno": {
        # Scale plates 0-5, bone B C.
        "armor": {**named("012345", FIRE_RED), **named("BC", "a5885a e6d09a")},
        # Cloth 0-4 and its hem h, leather w-z, linen D B C.
        "light": {**named("012345", FIRE_RED), "h": "3b1022", **named("wxyz", "331c1b 633620 975c2e c4803f"), **named("DBC", "7b5f43 b0915f e3cd9c")},
        "heavy": {"plate": "15121d 231e30 353049 4d4666 6d6488 978dab", "cord": "3d0c1c 6b1420 a02224 d23a2a f2643a ff9a5e",
                  "trim": "4f2811 86501a bd7c22 e3a836 f8d366 fff2ae", "dark": "0c0a12"},
        # Coloured blades 0-5, iron i-k, leather w-y, bone blades a-e, brass m-o.
        "weapon": {**named("012345", "1a0b16 3b1022 671a28 98282a d4502f ff9552"), **named("ijk", "231e30 3a3450 625a80"), **named("wxy", "331c1b 633620 975c2e"),
                   **named("abcde", "6d5140 97774f c4a56f e6cd96 fbefc4"), **named("mno", "6e3f16 b8771f f3c64c")},
    },
    "light": {
        # Ivory scales with gilded edges: the second shade is gold instead of violet.
        "armor": {**named("012345", IVORY), "1": "c28a32", **named("BC", "c98426 ffd65c")},
        "light": {**named("012345", IVORY), "h": "dc9a2c", **named("wxyz", "5a3314 945c1e cf8f2d f6c552"), **named("DBC", "5068ac 7f9edc b7d5f9")},
        "heavy": {"plate": "5a2c14 965a18 c98a24 e8b23e fad670 fff6c4", "cord": "24306e 3350a0 4a78d0 659cec 90c2fc d2eaff",
                  "trim": "6b5a7c 9b88a6 cbbcc6 ebe0da fbf6ec ffffff", "dark": "1b1230"},
        "weapon": {**named("012345", "3f1f18 74400f b06d1d e09e2e f9cd4e fff2a6"), **named("ijk", "38406a 5f70a4 98afd8"), **named("wxy", "28315a 435590 6c84c2"),
                   **named("abcde", "8d7a9a b8a6b4 dccfcd f4ecdf ffffff"), **named("mno", "9b88a6 dacdd0 fffaf0")},
    },
}
