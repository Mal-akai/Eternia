# Statues of heroes (design, not built yet)

Claude's design from 1 Jan 2027, paused the same night. GOD has not confirmed any of it. No game code exists yet.

- **When:** `Chronicle.deed` asks for a statue after a great deed: a mythical beast, a dragon, a boss, a volcano put to sleep,
  a settlement that became a City, the first to understand a late technology. Never for bombs.
- **Where:** the nearest of the six cities, about 4 places in each. One statue for each hero in a city. When a city is full,
  a hero with several statues gives way first, then the smallest and oldest deed. Later deeds are added to the plaque.
- **How:** masons put up a veiled statue at once; it is unveiled the next morning. A statue that vanished is put up again.
- **In a player's own settlement** (Village or bigger) its people give the hero the statue as an item, to place anywhere.
  A stranger can't take it.
- **Look:** three blocks high: a plinth with the name, and the player's own skin turned to stone by a block entity renderer
  (`SkinManager`, pixels of a `DynamicTexture`, default skins from the resources). Each city has its own material: Veyr
  marble and gold, Ordel green bronze, Thessa sandstone, Keldran black iron, Harth oak, Serevan slate. The pose and what
  the hero holds follow the deed: a sword and a skull, a book, a staff, a banner, a shield, a lantern.
- **What players do with it:** a right-click tells the story. A flower laid at its feet gives a little luck once a day and
  tells the hero. People in the city talk about it.
- **For the owner:** `/statues raise <player> <pose> <text>` honours someone at an event, `/statues off` ends it all.
- **Easy to take out:** statues are blocks put down after a deed; no city plan is changed.

`tools/StatueSpots.java` finds free lawn beside a street in the five drawn cities and draws a map of each
(`java -cp build/classes/java/main tools/StatueSpots.java`, pictures in /tmp/maps). Places still have to be chosen from it,
and by hand for Veyr. Serevan's Cairn Garden has no statue on purpose.
