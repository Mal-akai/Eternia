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
    "glacial": {
        "armor": {**named("012345", "16204a 28488c 4a86c8 86c4ea c4ecfa ffffff"), **named("BC", "6cc4ea e6fcff")},
        # Deep blue cloth with a frosted hem, grey hide.
        "light": {**named("012345", "0f1838 1c2f66 2f559e 4c86cc 7cbce8 c8f0ff"), "h": "e2f3fb", **named("wxyz", "2a2634 4c4658 7c7488 aaa4b4"), **named("DBC", "6f86a8 a9c0d6 e6f4fb")},
        "heavy": {"plate": "1c2440 35456e 5a74a0 8ca8c8 c2d8e8 ffffff", "cord": "0a3a52 0f5f7a 1690a4 2cc0c4 74e6dc d0fff4",
                  "trim": "3a62a0 6aa0d8 a4d4f2 d4f2fc f4fdff ffffff", "dark": "0a1026"},
        "weapon": {**named("012345", "10204e 1e4690 3a86cc 74c6ee b8f0fc ffffff"), **named("ijk", "2c3658 566890 96aecc"), **named("wxy", "123e52 1c6478 2f96a0"),
                   **named("abcde", "5674a8 88aad4 b8d6ee e0f4fc ffffff"), **named("mno", "5a6a8c 9cb2cc e4f0f8")},
    },
    "earth": {
        # Bark scales with moss growing on their edges, forest cloth, flint blades.
        "armor": {**named("012345", "22141a 5f8a2e 5c3a26 8a5a34 b5824a e6c288"), **named("BC", "9a8460 efe0b6")},
        "light": {**named("012345", "17201e 24402e 3c6a38 629444 96bc58 d4e08c"), "h": "c88a3c", **named("wxyz", "2e1a18 5a3422 8a5630 c08a4c"), **named("DBC", "7a6848 b09a6c e2d2a0")},
        "heavy": {"plate": "24161a 4c2e24 805030 b07c48 dcae70 f8dca4", "cord": "16301e 2a582a 4a8834 74b444 aad868 dcf4a0",
                  "trim": "5a4c44 8c7c68 bcac8c dccfac f2e8cc fffbe8", "dark": "120c0e"},
        "weapon": {**named("012345", "10281e 1c5034 34883e 66b850 a8dc70 e8facc"), **named("ijk", "30241e 5c4634 94744c"), **named("wxy", "2c1a18 523222 80542e"),
                   **named("abcde", "4c4640 7c7464 aca286 d6ccaa f6f0d8"), **named("mno", "74381c b86a30 f0ac5c")},
    },
    "tempest": {
        # Air: teal feathers, pearl plates and pale gold.
        "armor": {**named("012345", "12343e 1f5f68 2f949a 5cc4bc a6e8d8 f2fff6"), **named("BC", "c8a85c faf0cc")},
        "light": {**named("012345", "0e2c38 17525e 268088 4cb4ae 94dcc8 e0faec"), "h": "f4e4b0", **named("wxyz", "3a2630 6a4a48 9c765c d0ac80"), **named("DBC", "7fa8a8 bcd8cc f2f6e4")},
        "heavy": {"plate": "2a4a56 4f7c84 86b4b0 bcdccc e8f4e0 ffffff", "cord": "0a2e40 0f5260 188084 2cb4a4 74e0c4 ccfce4",
                  "trim": "6a4a24 a07a34 d0a850 ecd080 faecb4 fffce4", "dark": "081a22"},
        "weapon": {**named("012345", "0e3240 17606c 28a09c 62d4bc b4f4d8 f6fff0"), **named("ijk", "2a4450 4c7a84 8cbcbc"), **named("wxy", "3a2630 6a4a48 9c765c"),
                   **named("abcde", "6a9a9c 9cc4bc c8e4d4 eaf8e8 ffffff"), **named("mno", "86602c cca04c f6dc90")},
    },
    "withered": {
        # Darkness: violet scales and cloth, black plate, old bone.
        "armor": {**named("012345", "0e0a16 2a1640 4c2672 7a3eae ac6ce0 dcb0ff"), **named("BC", "a89878 ece0c0")},
        "light": {**named("012345", "0e0a16 24143a 40226a 6a3aa0 9c62d4 d0a4f8"), "h": "d8c8a0", **named("wxyz", "16121c 2c2636 4a4258 70667e"), **named("DBC", "6e6250 a89a7c e0d4b0")},
        "heavy": {"plate": "0c0a12 1c1826 302a40 4a4260 6e6488 a498bc", "cord": "2a0c48 4e1880 7c2cc0 a850ec cc8cff f0d0ff",
                  "trim": "4a3e34 84745a b8a884 dccfaa f2e8c8 fffbea", "dark": "08060c"},
        "weapon": {**named("012345", "160a26 34125c 5e2498 9444d4 c884ff f2d8ff"), **named("ijk", "16121c 2e283a 544c68"), **named("wxy", "2a1230 4a2256 6e387c"),
                   **named("abcde", "4c4238 82745e b8aa88 e0d4b0 fbf4dc"), **named("mno", "5c5040 a09274 e4d8b4")},
    },
}
