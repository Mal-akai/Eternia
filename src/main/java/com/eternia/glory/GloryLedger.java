package com.eternia.glory;

import java.math.BigInteger;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;

public final class GloryLedger extends SavedData {
    private static final net.minecraft.world.level.saveddata.SavedDataType<GloryLedger> TYPE = new net.minecraft.world.level.saveddata.SavedDataType<>(
        net.minecraft.resources.Identifier.fromNamespaceAndPath("eternia","glory"), GloryLedger::new,
        net.minecraft.nbt.CompoundTag.CODEC.xmap(tag -> GloryLedger.load(tag,null), v -> v.save(new net.minecraft.nbt.CompoundTag(),null)),null);

   private final Map<UUID, GloryLedger.PendingPhysicalCoin> pendingPhysicalCoins = new LinkedHashMap<>();
   private final Map<UUID, GloryLedger.Account> accounts = new HashMap<>();
   // Ordinary coins share the account and save file, never the divine balance or wager ledger.
   private final Map<UUID, Long> ordinaryBalances = new HashMap<>();
   private final Map<UUID, GloryLedger.LockedWager> wagers = new LinkedHashMap<>();
   private final Map<UUID, Map<UUID, GloryLedger.Receipt>> inbox = new HashMap<>();
   private long flipHeads;
   private long flipTails;
   private static final String FILENAME = "eternia_glory";
   private boolean corruptedCoins;
   private boolean corruptedWagers;

   public static GloryLedger get(MinecraftServer server) {
      return (GloryLedger)server.getDataStorage().computeIfAbsent(TYPE);
   }

   /**
    * The game saves a player's carried coins the moment they leave, but the bank only every few minutes. A crash in between
    * would give back what was already taken out, or lose what was just put in, so the bank is written now too.
    */
   public static void onLogout(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent event) {
      if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer p) p.level().getServer().getDataStorage().scheduleSave();
   }

   public static GloryLedger load(CompoundTag tag, Provider registries) {
      GloryLedger ledger = new GloryLedger();
      ledger.flipHeads = Math.max(0L, tag.getLongOr("flip_heads",0L));
      ledger.flipTails = Math.max(0L, tag.getLongOr("flip_tails",0L));
      ListTag entries = tag.getListOrEmpty("accounts");

      for (int i = 0; i < entries.size(); i++) {
         CompoundTag e = entries.getCompoundOrEmpty(i);

         try {
            UUID id = UUID.fromString(e.getStringOr("uuid",""));
            long value = e.getLongOr("balance",0L);
            if (value < 0L) {
               GloryMod.LOGGER.error("Negative Glory in account {}", id);
            } else {
               String name = e.getStringOr("name","");
               ledger.accounts.put(id, new GloryLedger.Account(id, name.isBlank() ? id.toString() : name, value));
               long ordinary = e.getLongOr("ordinary_copper", 0L);
               if (ordinary < 0L) GloryMod.LOGGER.error("Negative ordinary currency in account {}", id);
               else if (ordinary > 0L) ledger.ordinaryBalances.put(id, ordinary);
            }
         } catch (RuntimeException var13) {
            GloryMod.LOGGER.error("Malformed Glory account record #{}", i, var13);
         }
      }

      for (Tag element : tag.getListOrEmpty("locked_wagers")) {
         try {
            CompoundTag w = (CompoundTag)element;
            GloryLedger.LockedWager wager = new GloryLedger.LockedWager(
               UUID.fromString(w.getStringOr("id","")),
               UUID.fromString(w.getStringOr("challenger","")),
               UUID.fromString(w.getStringOr("challengee","")),
               w.getLongOr("stake",0L),
               w.getBooleanOr("call_heads",false),
               w.getBooleanOr("heads",false),
               UUID.fromString(w.getStringOr("winner",""))
            );
            if (wager.stake() <= 0L || wager.stake() > 4611686018427387903L || !ledger.hasAccount(wager.winner())) {
               throw new IllegalArgumentException("Invalid wager");
            }

            ledger.wagers.put(wager.id(), wager);
         } catch (RuntimeException var15) {
            GloryMod.LOGGER.error("CRITICAL: Could not deserialize one locked Glory wager. Restore data backup before proceeding.", var15);
            ledger.corruptedWagers = true;
         }
      }

      for (Tag element : tag.getListOrEmpty("offline_receipts")) {
         try {
            CompoundTag n = (CompoundTag)element;
            UUID receiver = UUID.fromString(n.getStringOr("receiver",""));
            UUID sender = UUID.fromString(n.getStringOr("sender",""));
            BigInteger total = new BigInteger(n.getStringOr("total",""));
            long count = n.getLongOr("count",0L);
            if (total.signum() >= 0 && count > 0L) {
               ledger.inbox
                  .computeIfAbsent(receiver, unused -> new HashMap<>())
                  .put(sender, new GloryLedger.Receipt(sender, n.getStringOr("name",""), total, count));
            }
         } catch (RuntimeException var12) {
            GloryMod.LOGGER.warn("Invalid offline Glory receipt ignored", var12);
         }
      }

      for (Tag element : tag.getListOrEmpty("pending_physical_coins")) {
         try {
            CompoundTag coin = (CompoundTag)element;
            if (!eternia.port.NbtCompat.contains(coin,"x",6) || !eternia.port.NbtCompat.contains(coin,"y",6) || !eternia.port.NbtCompat.contains(coin,"z",6)) {
               throw new IllegalArgumentException("Pending coin coordinates are missing");
            }

            GloryLedger.PendingPhysicalCoin pending = new GloryLedger.PendingPhysicalCoin(
               UUID.fromString(coin.getStringOr("id","")),
               UUID.fromString(coin.getStringOr("thrower","")),
               coin.getStringOr("dimension",""),
               coin.getDoubleOr("x",0d),
               coin.getDoubleOr("y",0d),
               coin.getDoubleOr("z",0d)
            );
            validatePhysicalCoin(pending);
            if (ledger.pendingPhysicalCoins.putIfAbsent(pending.id(), pending) != null) {
               throw new IllegalArgumentException("Duplicate pending physical coin ID");
            }
         } catch (RuntimeException var14) {
            GloryMod.LOGGER.error("CRITICAL: Could not deserialize a pending physical God Coin; preserve the world backup", var14);
            ledger.corruptedCoins = true;
         }
      }

      return ledger;
   }

   private void checkLedgerWritable() {
      if (this.corruptedWagers) {
         throw new IllegalStateException("Locked wager data is corrupted; restore a server backup");
      } else if (this.corruptedCoins) {
         throw new IllegalStateException("Pending God Coin data is corrupted; restore a server backup");
      }
   }

   public CompoundTag save(CompoundTag root, Provider registries) {
      this.checkLedgerWritable();
      ListTag entries = new ListTag();

      for (GloryLedger.Account a : this.accounts.values()) {
         CompoundTag e = new CompoundTag();
         e.putString("uuid", a.id.toString());
         e.putString("name", a.name);
         e.putLong("balance", a.balance);
         e.putLong("ordinary_copper", this.ordinaryBalance(a.id));
         entries.add(e);
      }

      root.put("accounts", entries);
      root.putLong("flip_heads", this.flipHeads);
      root.putLong("flip_tails", this.flipTails);
      ListTag locked = new ListTag();

      for (GloryLedger.LockedWager wager : this.wagers.values()) {
         CompoundTag w = new CompoundTag();
         w.putString("id", wager.id().toString());
         w.putString("challenger", wager.challenger().toString());
         w.putString("challengee", wager.challengee().toString());
         w.putString("winner", wager.winner().toString());
         w.putLong("stake", wager.stake());
         w.putBoolean("call_heads", wager.challengeeHeads());
         w.putBoolean("heads", wager.heads());
         locked.add(w);
      }

      root.put("locked_wagers", locked);
      ListTag receipts = new ListTag();

      for (Map.Entry<UUID, Map<UUID, GloryLedger.Receipt>> recipient : this.inbox.entrySet()) {
         for (GloryLedger.Receipt receipt : recipient.getValue().values()) {
            CompoundTag n = new CompoundTag();
            n.putString("receiver", recipient.getKey().toString());
            n.putString("sender", receipt.sender().toString());
            n.putString("name", receipt.name());
            n.putString("total", receipt.total().toString());
            n.putLong("count", receipt.transfers());
            receipts.add(n);
         }
      }

      root.put("offline_receipts", receipts);
      ListTag tosses = new ListTag();

      for (GloryLedger.PendingPhysicalCoin pending : this.pendingPhysicalCoins.values()) {
         CompoundTag c = new CompoundTag();
         c.putString("id", pending.id().toString());
         c.putString("thrower", pending.thrower().toString());
         c.putString("dimension", pending.dimension());
         c.putDouble("x", pending.x());
         c.putDouble("y", pending.y());
         c.putDouble("z", pending.z());
         tosses.add(c);
      }

      root.put("pending_physical_coins", tosses);
      root.putInt("schema", 5);
      return root;
   }

   private static void validatePhysicalCoin(GloryLedger.PendingPhysicalCoin pending) {
      if (pending.dimension() == null
         || pending.dimension().isBlank()
         || !Double.isFinite(pending.x())
         || !Double.isFinite(pending.y())
         || !Double.isFinite(pending.z())) {
         throw new IllegalArgumentException("Invalid physical coin dimension or coordinates");
      }
   }

   public void queuePhysicalCoin(GloryLedger.PendingPhysicalCoin pending) {
      this.checkLedgerWritable();
      Objects.requireNonNull(pending, "pending");
      validatePhysicalCoin(pending);
      if (this.pendingPhysicalCoins.putIfAbsent(pending.id(), pending) != null) {
         throw new IllegalArgumentException("Coin toss ID already in use");
      } else {
         this.setDirty();
      }
   }

   public Optional<GloryLedger.PendingPhysicalCoin> physicalCoin(UUID id) {
      return Optional.ofNullable(this.pendingPhysicalCoins.get(id));
   }

   public Collection<GloryLedger.PendingPhysicalCoin> pendingPhysicalCoins() {
      return List.copyOf(this.pendingPhysicalCoins.values());
   }

   public boolean finishPhysicalCoin(UUID id) {
      this.checkLedgerWritable();
      if (this.pendingPhysicalCoins.remove(id) == null) {
         return false;
      } else {
         this.setDirty();
         return true;
      }
   }

   public void register(UUID id, String name) {
      this.checkLedgerWritable();
      GloryLedger.Account old = this.accounts.get(id);
      if (old == null || !old.name.equals(name)) {
         this.accounts.put(id, new GloryLedger.Account(id, name, old == null ? 0L : old.balance));
         this.setDirty();
      }
   }

   public long balance(UUID id) {
      GloryLedger.Account a = this.accounts.get(id);
      return a == null ? 0L : a.balance;
   }

   /** Registered account's ordinary balance in copper units. Legacy accounts begin at zero. */
   public long ordinaryBalance(UUID id) { return this.ordinaryBalances.getOrDefault(id, 0L); }

   public void setOrdinary(UUID id, long amount) {
      this.checkLedgerWritable();
      GloryMath.requireNonnegative(amount);
      if (!hasAccount(id)) throw new IllegalArgumentException("Unknown Eternia currency account");
      if (amount == 0L) this.ordinaryBalances.remove(id);
      else this.ordinaryBalances.put(id, amount);
      this.setDirty();
   }

   /** Bank-to-bank transfer; both checks complete before mutating either account. */
   public void transferOrdinary(UUID sender, UUID receiver, long amount) {
      this.checkLedgerWritable();
      GloryMath.requirePositive(amount);
      if (sender.equals(receiver) || !hasAccount(sender) || !hasAccount(receiver))
         throw new IllegalArgumentException("Invalid currency beneficiary");
      long from = GloryMath.subtract(ordinaryBalance(sender), amount);
      long to = GloryMath.add(ordinaryBalance(receiver), amount);
      setOrdinary(sender, from);
      setOrdinary(receiver, to);
   }

   public boolean hasAccount(UUID id) {
      return this.accounts.containsKey(id);
   }

   public Optional<UUID> findByName(String name) {
      return this.accounts.values().stream().filter(a -> a.name.equalsIgnoreCase(name)).map(GloryLedger.Account::id).findFirst();
   }

   public String name(UUID id) {
      GloryLedger.Account a = this.accounts.get(id);
      return a == null ? id.toString() : a.name;
   }

   public List<GloryLedger.Entry> sorted() {
      return this.accounts
         .values()
         .stream()
         .map(a -> new GloryLedger.Entry(a.id, a.name, a.balance))
         .sorted(Comparator.comparingLong(GloryLedger.Entry::balance).reversed().thenComparing(GloryLedger.Entry::name, String.CASE_INSENSITIVE_ORDER))
         .toList();
   }

   public Set<String> knownNames() {
      HashSet<String> names = new HashSet<>();

      for (GloryLedger.Account a : this.accounts.values()) {
         names.add(a.name);
      }

      return names;
   }

   private long reservedPayout(UUID id) {
      long sum = 0L;

      for (GloryLedger.LockedWager wager : this.wagers.values()) {
         if (wager.winner().equals(id)) {
            sum = Math.addExact(sum, Math.multiplyExact(wager.stake(), 2L));
         }
      }

      return sum;
   }

   public void set(UUID id, long value) {
      this.checkLedgerWritable();
      GloryMath.requireNonnegative(value);
      GloryLedger.Account a = this.accounts.get(id);
      if (a == null) {
         throw new IllegalArgumentException("Unknown Glory account");
      } else if (value > Long.MAX_VALUE - this.reservedPayout(id)) {
         throw new IllegalArgumentException("Balance would overflow an outstanding Glory wager payout");
      } else {
         this.accounts.put(id, new GloryLedger.Account(id, a.name, value));
         this.setDirty();
      }
   }

   public void transfer(UUID sender, UUID receiver, long amount) {
      this.checkLedgerWritable();
      if (sender.equals(receiver)) {
         throw new IllegalArgumentException("You cannot transfer to yourself");
      } else if (this.hasAccount(sender) && this.hasAccount(receiver)) {
         long afterSender = GloryMath.subtract(this.balance(sender), amount);
         long afterReceiver = GloryMath.add(this.balance(receiver), amount);
         if (afterReceiver > Long.MAX_VALUE - this.reservedPayout(receiver)) {
            throw new IllegalArgumentException("Recipient's balance cannot accommodate an outstanding wager");
         } else {
            this.set(sender, afterSender);
            this.set(receiver, afterReceiver);
         }
      } else {
         throw new IllegalArgumentException("Unknown Glory account");
      }
   }

   public Collection<GloryLedger.LockedWager> lockedWagers() {
      return List.copyOf(this.wagers.values());
   }

   public boolean isLockedParticipant(UUID id) {
      return this.wagers.values().stream().anyMatch(w -> w.challenger().equals(id) || w.challengee().equals(id));
   }

   public GloryLedger.LockedWager lockWager(UUID challenger, UUID challengee, long stake, boolean callHeads, boolean heads) {
      this.checkLedgerWritable();
      if (challenger.equals(challengee)) {
         throw new IllegalArgumentException("Cannot challenge yourself");
      } else if (!this.hasAccount(challenger) || !this.hasAccount(challengee)) {
         throw new IllegalArgumentException("Unknown account");
      } else if (!this.isLockedParticipant(challenger) && !this.isLockedParticipant(challengee)) {
         long pot = WagerMath.pot(stake);
         long challengerAfter = GloryMath.subtract(this.balance(challenger), stake);
         long challengeeAfter = GloryMath.subtract(this.balance(challengee), stake);
         UUID winner = WagerMath.challengeeWon(callHeads, heads) ? challengee : challenger;
         long winnerAfter = winner.equals(challenger) ? challengerAfter : challengeeAfter;
         Math.addExact(winnerAfter, pot);
         UUID id = UUID.randomUUID();
         GloryLedger.LockedWager locked = new GloryLedger.LockedWager(id, challenger, challengee, stake, callHeads, heads, winner);
         GloryLedger.Account a = this.accounts.get(challenger);
         GloryLedger.Account b = this.accounts.get(challengee);
         this.accounts.put(challenger, new GloryLedger.Account(challenger, a.name, challengerAfter));
         this.accounts.put(challengee, new GloryLedger.Account(challengee, b.name, challengeeAfter));
         this.wagers.put(id, locked);
         this.recordFlip(heads);
         this.setDirty();
         return locked;
      } else {
         throw new IllegalArgumentException("A player is already in an active wager");
      }
   }

   public Optional<GloryLedger.LockedWager> settle(UUID wagerId) {
      this.checkLedgerWritable();
      GloryLedger.LockedWager wager = this.wagers.get(wagerId);
      if (wager == null) {
         return Optional.empty();
      } else {
         long payout = WagerMath.pot(wager.stake());
         long next = GloryMath.add(this.balance(wager.winner()), payout);
         this.wagers.remove(wagerId);
         GloryLedger.Account winner = this.accounts.get(wager.winner());
         this.accounts.put(wager.winner(), new GloryLedger.Account(winner.id, winner.name, next));
         this.setDirty();
         return Optional.of(wager);
      }
   }

   public void recordOfflineTransfer(UUID recipient, UUID sender, String senderName, long amount) {
      this.checkLedgerWritable();
      GloryMath.requirePositive(amount);
      Map<UUID, GloryLedger.Receipt> notes = this.inbox.computeIfAbsent(recipient, unused -> new HashMap<>());
      GloryLedger.Receipt previous = notes.get(sender);
      BigInteger total = BigInteger.valueOf(amount);
      long count = 1L;
      if (previous != null) {
         total = previous.total().add(total);
         count = previous.transfers() == Long.MAX_VALUE ? Long.MAX_VALUE : previous.transfers() + 1L;
      }

      notes.put(sender, new GloryLedger.Receipt(sender, senderName, total, count));
      this.setDirty();
   }

   public List<GloryLedger.Receipt> takeOfflineReceipts(UUID recipient) {
      Map<UUID, GloryLedger.Receipt> notes = this.inbox.remove(recipient);
      if (notes != null && !notes.isEmpty()) {
         this.setDirty();
         return notes.values().stream().sorted(Comparator.comparing(GloryLedger.Receipt::name)).toList();
      } else {
         return List.of();
      }
   }

   public long flipHeads() {
      return this.flipHeads;
   }

   public long flipTails() {
      return this.flipTails;
   }

   public void recordFlip(boolean heads) {
      if (heads) {
         if (this.flipHeads < Long.MAX_VALUE) {
            this.flipHeads++;
         }
      } else if (this.flipTails < Long.MAX_VALUE) {
         this.flipTails++;
      }

      this.setDirty();
   }

   public static void onLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         GloryLedger ledger = get(player.level().getServer());
         ledger.register(player.getUUID(), player.getGameProfile().name());
         List<GloryLedger.Receipt> receipts = ledger.takeOfflineReceipts(player.getUUID());
         if (!receipts.isEmpty()) {
            BigInteger total = BigInteger.ZERO;

            for (GloryLedger.Receipt r : receipts) {
               total = total.add(r.total());
            }

            player.sendSystemMessage(Component.literal("§6✦ §eDivine Treasury: §aYou received " + total.toString() + " Glory while offline!"));
            int visible = Math.min(5, receipts.size());

            for (int i = 0; i < visible; i++) {
               GloryLedger.Receipt receipt = receipts.get(i);
               player.sendSystemMessage(
                  Component.literal(
                     "§6✦ §e"
                        + receipt.name()
                        + ": §f"
                        + receipt.total()
                        + " Glory"
                        + (receipt.transfers() > 1L ? " (" + receipt.transfers() + " transfers)" : "")
                  )
               );
            }

            if (receipts.size() > visible) {
               player.sendSystemMessage(Component.literal("§7And " + (receipts.size() - visible) + " other sender(s)."));
            }

            player.sendSystemMessage(Component.literal("§6✦ §eCurrent balance: §f" + ledger.balance(player.getUUID())));
         }
      }
   }

   private record Account(UUID id, String name, long balance) {
   }

   public record Entry(UUID id, String name, long balance) {
   }

   public record LockedWager(UUID id, UUID challenger, UUID challengee, long stake, boolean challengeeHeads, boolean heads, UUID winner) {
   }

   public record PendingPhysicalCoin(UUID id, UUID thrower, String dimension, double x, double y, double z) {
   }

   public record Receipt(UUID sender, String name, BigInteger total, long transfers) {
   }
}
