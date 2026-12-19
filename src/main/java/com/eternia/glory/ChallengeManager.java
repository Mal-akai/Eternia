package com.eternia.glory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent.Post;

public final class ChallengeManager {
   public static final int INVITE_TICKS = 600;
   private static final Map<UUID, ChallengeManager.Invite> INVITES = new HashMap<>();
   private static final Set<UUID> ANIMATING_WAGERS = new HashSet<>();
   private static MinecraftServer currentServer;

   private ChallengeManager() {
   }

   private static void switchServer(MinecraftServer server) {
      if (currentServer != server) {
         INVITES.clear();
         ANIMATING_WAGERS.clear();
         currentServer = server;
      }
   }

   private static void send(ServerPlayer player, String text) {
      if (player != null) {
         player.sendSystemMessage(Component.literal("§6✦ §e" + text));
      }
   }

   private static boolean reserved(UUID id, GloryLedger ledger) {
      if (ledger.isLockedParticipant(id)) {
         return true;
      } else {
         for (ChallengeManager.Invite invite : INVITES.values()) {
            if (invite.challenger().equals(id) || invite.challengee().equals(id)) {
               return true;
            }
         }

         return false;
      }
   }

   public static String issue(ServerPlayer challenger, ServerPlayer challengee, long stake) {
      MinecraftServer server = challenger.level().getServer();
      switchServer(server);
      GloryLedger ledger = GloryLedger.get(server);
      if (challenger.getUUID().equals(challengee.getUUID())) {
         return "You cannot challenge yourself.";
      } else {
         try {
            WagerMath.pot(stake);
         } catch (RuntimeException var9) {
            return "Wager must be positive and no greater than 4611686018427387903.";
         }

         if (reserved(challenger.getUUID(), ledger) || reserved(challengee.getUUID(), ledger)) {
            return "One of those players already has a pending or active challenge.";
         } else if (ledger.balance(challenger.getUUID()) < stake) {
            return "You don't have enough stored Glory for this wager.";
         } else {
            INVITES.put(challengee.getUUID(), new ChallengeManager.Invite(challenger.getUUID(), challengee.getUUID(), stake, server.getTickCount() + 600));
            send(
               challenger,
               "You challenged " + challengee.getGameProfile().name() + " for " + stake + " Glory each. They choose Heads or Tails (30 seconds)."
            );
            send(
               challengee,
               challenger.getGameProfile().name()
                  + " challenges you to a "
                  + stake
                  + " Glory coin flip! Both wager "
                  + stake
                  + "; winner receives "
                  + 2L * stake
                  + "."
            );
            Component acceptHeads = Component.literal("[CALL HEADS]")
               .withStyle(style -> style.withColor(ChatFormatting.GOLD).withClickEvent(new ClickEvent.RunCommand( "/glory challenge accept heads")));
            Component acceptTails = Component.literal("[CALL TAILS]")
               .withStyle(style -> style.withColor(ChatFormatting.YELLOW).withClickEvent(new ClickEvent.RunCommand( "/glory challenge accept tails")));
            Component deny = Component.literal("[DENY]")
               .withStyle(style -> style.withColor(ChatFormatting.RED).withClickEvent(new ClickEvent.RunCommand( "/glory challenge deny")));
            challengee.sendSystemMessage(
               Component.literal("§6✦ §eChoose your prediction: ")
                  .append(acceptHeads)
                  .append(Component.literal(" §7| "))
                  .append(acceptTails)
                  .append(Component.literal(" §7| "))
                  .append(deny)
            );
            return null;
         }
      }
   }

   public static String accept(ServerPlayer challengee, boolean heads) {
      MinecraftServer server = challengee.level().getServer();
      switchServer(server);
      ChallengeManager.Invite invite = INVITES.get(challengee.getUUID());
      if (invite == null) {
         return "You have no pending challenge.";
      } else if (server.getTickCount() >= invite.expiresAt()) {
         INVITES.remove(challengee.getUUID());
         return "That challenge expired.";
      } else {
         ServerPlayer challenger = server.getPlayerList().getPlayer(invite.challenger());
         if (challenger == null) {
            INVITES.remove(challengee.getUUID());
            return "Challenger has gone offline; the invitation was cancelled.";
         } else {
            GloryLedger ledger = GloryLedger.get(server);
            if (ledger.balance(invite.challenger()) >= invite.stake() && ledger.balance(invite.challengee()) >= invite.stake()) {
               boolean resultHeads = challengee.getRandom().nextBoolean();

               GloryLedger.LockedWager lock;
               try {
                  lock = ledger.lockWager(invite.challenger(), invite.challengee(), invite.stake(), heads, resultHeads);
               } catch (RuntimeException var10) {
                  GloryMod.LOGGER.warn("Glory challenge acceptance rejected", var10);
                  return "Challenge couldn't be accepted: " + var10.getMessage();
               }

               INVITES.remove(challengee.getUUID());
               ANIMATING_WAGERS.add(lock.id());
               send(
                  challenger,
                  challengee.getGameProfile().name()
                     + " accepted and called "
                     + (heads ? "HEADS" : "TAILS")
                     + ". "
                     + invite.stake()
                     + " Glory was secured from each player."
               );
               send(challengee, "You called " + (heads ? "HEADS" : "TAILS") + ". " + invite.stake() + " Glory secured from each player. Watch the coin!");

               try {
                  CoinFlipManager.startChallenge(challenger, challengee, resultHeads, lock.id());
               } catch (RuntimeException var9) {
                  GloryMod.LOGGER.error("Challenge animation failed; completing the already-locked match", var9);
                  onResult(server, lock.id(), true);
               }

               return null;
            } else {
               return "Both players must have enough stored Glory when the challenge is accepted.";
            }
         }
      }
   }

   public static String deny(ServerPlayer challengee) {
      switchServer(challengee.level().getServer());
      ChallengeManager.Invite invite = INVITES.remove(challengee.getUUID());
      if (invite == null) {
         return "You have no pending challenge.";
      } else {
         send(challengee.level().getServer().getPlayerList().getPlayer(invite.challenger()), challengee.getGameProfile().name() + " declined your challenge.");
         return "Challenge declined. No Glory was deducted.";
      }
   }

   public static String cancel(ServerPlayer challenger) {
      switchServer(challenger.level().getServer());

      for (ChallengeManager.Invite invite : new ArrayList<>(INVITES.values())) {
         if (invite.challenger().equals(challenger.getUUID())) {
            INVITES.remove(invite.challengee());
            send(challenger.level().getServer().getPlayerList().getPlayer(invite.challengee()), challenger.getGameProfile().name() + " cancelled the challenge.");
            return "Challenge cancelled. No Glory was deducted.";
         }
      }

      return "You have no pending outgoing challenge to cancel.";
   }

   public static void onResult(MinecraftServer server, UUID matchId, boolean recovered) {
      switchServer(server);
      ANIMATING_WAGERS.remove(matchId);
      GloryLedger ledger = GloryLedger.get(server);

      Optional<GloryLedger.LockedWager> result;
      try {
         result = ledger.settle(matchId);
      } catch (RuntimeException var13) {
         GloryMod.LOGGER.error("CRITICAL: Glory wager {} could not settle; lock preserved", matchId, var13);
         return;
      }

      if (!result.isEmpty()) {
         GloryLedger.LockedWager wager = result.get();
         String winner = ledger.name(wager.winner());
         String side = wager.heads() ? "HEADS" : "TAILS";
         long payout = WagerMath.pot(wager.stake());

         for (UUID playerId : List.of(wager.challenger(), wager.challengee())) {
            ServerPlayer player = server.getPlayerList().getPlayer(playerId);
            if (player != null) {
               send(player, "DIVINE VERDICT: " + side + "! " + winner + " wins " + payout + " Glory" + (recovered ? " (resolved after restart)" : "") + ".");
            }
         }

         GloryMod.LOGGER
            .info(
               "Glory WAGER settled match={} challenger={} challengee={} winner={} stake={} result={}",
               new Object[]{matchId, wager.challenger(), wager.challengee(), wager.winner(), wager.stake(), side}
            );
      }
   }

   public static void onTick(Post event) {
      MinecraftServer server = event.getServer();
      switchServer(server);
      int tick = server.getTickCount();

      for (ChallengeManager.Invite invite : new ArrayList<>(INVITES.values())) {
         if (tick >= invite.expiresAt()
            || server.getPlayerList().getPlayer(invite.challenger()) == null
            || server.getPlayerList().getPlayer(invite.challengee()) == null) {
            INVITES.remove(invite.challengee());
            send(server.getPlayerList().getPlayer(invite.challenger()), "Your coin-flip invitation expired or was cancelled.");
         }
      }

      for (GloryLedger.LockedWager wager : GloryLedger.get(server).lockedWagers()) {
         if (!ANIMATING_WAGERS.contains(wager.id())) {
            onResult(server, wager.id(), true);
         }
      }
   }

   public static void onLogout(PlayerLoggedOutEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         MinecraftServer server = player.level().getServer();
         if (server != null) {
            switchServer(server);

            for (ChallengeManager.Invite invite : new ArrayList<>(INVITES.values())) {
               if (invite.challenger().equals(player.getUUID()) || invite.challengee().equals(player.getUUID())) {
                  INVITES.remove(invite.challengee());
                  UUID other = invite.challenger().equals(player.getUUID()) ? invite.challengee() : invite.challenger();
                  send(server.getPlayerList().getPlayer(other), "Coin challenge cancelled because the other player disconnected.");
               }
            }
         }
      }
   }

   public static void onStopping(ServerStoppingEvent event) {
      MinecraftServer server = event.getServer();
      if (server == currentServer) {
         for (GloryLedger.LockedWager wager : GloryLedger.get(server).lockedWagers()) {
            onResult(server, wager.id(), true);
         }

         INVITES.clear();
         ANIMATING_WAGERS.clear();
         currentServer = null;
      }
   }

   private record Invite(UUID challenger, UUID challengee, long stake, int expiresAt) {
   }
}
