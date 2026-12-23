# Core implementation requirements — death, True Soul, Monarch interactions and spiritual combat

_Archived from GitHub issue #7 on 23 Dec 2026 (GitHub cleanup requested by GOD/Noxys). The discussion is preserved here as reference; open work from it is tracked in the master backlog (#1)._

# Author clarifications: character lifecycle, True Soul, Monarch interactions and native combat
Noxys answered five major design questions on 19 Dec 2026. These are shared requirements for the core engine and content, not a request to interrupt the active native souls/Dragonkind tracks. Use alongside #5, #7, #12, #13 and the backlog #3.

## 1. Death versus reincarnation
**Confirmed gameplay:** ordinary player death loses energy but keeps inventory. The lore explanation for why some entities respawn while others do not remains unresolved. Do not invent a lore explanation, erase a player's identity/Word, or treat every Minecraft respawn as a new incarnation. For now maintain ordinary respawn continuity as a technical behavior, and distinguish actual permanent embodiment termination and metaphysical reincarnation. Existing rules for non-player souls travelling to Gaia's sun remain canon. Exact energy types and loss amounts, recovery mechanism and allocation preservation are not yet finalized; choose provisional balance and avoid irreversible resets or duplication. 
**Desired separate system / proposal:** pickpocketing to enable player theft/looting without mandatory inventory drops. Design its server-authoritative permission/claim/PvP policies, consent/server rules, attempt limits, stealing constraints, inventory transaction safety, anti-exploit and recovery. No change to keep-inventory rule; no automatic unrestricted theft.

## 2. True Soul and Word authority
**Confirmed:** A person generally becomes a True Soul when they shed the trappings of Systemus and realize they are simply a soul. At this stage they unlock actual usage of their Word; then master it through deeper understanding of meaning and how far it reaches. Keep "generally" rather than assuming every case requires an identical event or character path. 
- Latent Word identity precedes awakening. Compatible ordinary/racial/learned/externally supplied powers need not be the same as directly wielding the Word. Do not grant direct Word authority just because a descriptor is assigned. Keep separate Word identity/known/reveal, True Soul, understanding/mastery, Enlightenment, Crown/Nth, and source ownership. Exact progression gates, partial expressions, Nth spending, and exceptional cases still need design.
- **Implementation recommendation:** typed operations, per-Word restrictions and mastery, attach prerequisite/source/target/resource/priority/resistance/persistence metadata, validate on server, begin restricted proof of concept rather than enabling every catalog entry or administrative command. Test latent authority denied, legitimate awakening unlocks approved operation, mastery reveals additional meaning only if explicitly authored, no other player's Word theft.

## 3. Natural start and Systemus
**Confirmed:** Without Systemus players begin naturally, not via forced Systemus character creation. The project will implement Systemus. When implementing its tutorial/character creation (cf. White Room and Word-first wishes), distinguish initial natural start from the Systemus-active onboarding path. Preserve era/story return flag, forced ordinary Monarch attachment when active, current exceptions, and known latent Word compatibility. Exact timing, race/starting-power choices and post-return flow remain design work. Do not automatically choose existing final racial evolutions, retroactively replace a player's existing identity, or force the tutorial on every pre-Systemus login. 

## 4. Native spiritual damage and combat
**Confirmed direction:** use the functions served by Tensura's spiritual damage and related combat systems as references, rebuilt as native Eternia functionality. #12 crosswalk applies. Do not import proprietary code, exact third-party skills/assets or build required dependencies.
- Audit authorized legacy call sites and desired combat behaviors (damage to spiritual vs physical health, resistance, nullification, defense penetration, recovery, statuses, healing). Define native typed damage and effect sources; separate current Tao, max Tao/capacity, spiritual wounds, physical HP, status and depowering. Preserve meaningful counters and multiple viable builds, not a single universal bypass or mandatory skill. Distinguish spiritual injury from Monarch severance, Soul Devouring, and ordinary Tao depletion.
- Exact spiritual injury rules and recovery mechanics need a reviewable native spec based on intended legacy function. Number tuning is delegated. Test mixed damage/resistance, duplicate event processing, bypass qualification, recovery/respawn, combat status lifecycle, death and multiplayer before declaring complete. No faithfully copied third-party gameplay names or effects unless generic/original/authorized. 

## 5. Monarch incompatibility and severance: capability interactions, not a fixed Word list
**Confirmed principle:** A power that truly prevents a Monarch's attachment, function, or existence may affect it. Intentional removal can happen in many ways. Accidental failure of attachment arises where the soul is incompatible or prevents attachment. Do not automatically assign every Word a Monarch exception by English meaning; define actual capability and circumstances. Examples (author-confirmed historical character actions; not blanket permissions for every future holder):
- Ketsu's soul **breaks the connection**.
- Cain **shattered the connection** (one of many possible approaches). Independent incarnations/Words: don't conflate historical characters merely by name.
- Mahō **transferred his Monarch away**.
- Jinrui **oversaturated and exploded his Monarch**.
- Other genuine prevention, incompatibility, disabling, destruction or lawful transfer mechanisms are possible.

**Implementation recommendation:** replace broad STANDARD/BLOCKED/DESTROYABLE placeholder policy with native typed lifecycle operations and rule checks over a shared Monarch entity/attachment contract. Candidate capabilities: reject/deny attachment, disconnect, disrupt/disable, shatter/destroy, transfer, overload. Distinguish *incompatible on attachment* vs *attached but disabled* vs *detached/destroyed* vs *moved to an eligible destination*; record cause/actor/source, recipient eligibility, whether actual destruction occurred, effect duration/persistence, provenance and authorized recovery/reattachment policy. Do not assume transfer destroys the Monarch, suppressing always detaches, or an accidental block equals granting the ability. Apply established accounting for actual loss of worker-owned power vs retained natural development; design exact transfer/break/overload semantics without duplication. Test normal enforced attachment, rejected attachment, distinct loss paths, repeat events, save/reload, authorized transfer recipient and worker/energy conservation. Build shared framework before encoding the examples, so other words can use it.

## Work Claude can continue without waiting for Noxys
- Finish #13 death finalization and persistent creature soul ledger; don't finalize player reincarnation semantics. Implement keepInventory + energy-loss path safely once coordinated; test preservation of identity/body investments.
- Shared ability, combat damage and status contract, native martial/Spell/Tao resource handling, typed source/capability rules as above; #12 legacy crosswalk audit. Separate host/Monarch IDs and event/ownership accounting.
- Refactor character onboarding flow around Systemus era flag and current identity, not final UI/race list. Existing rules/confirmed data can support registry scaffolding now.
- Continue Light and Darkness dragon vertical slices with #11; use shared soul/ability/status/damage/animation systems rather than bespoke copies.
- Keep public showcase deferred and numerical balance adjustable. Remaining lore unknowns are explicitly recorded; no need to re-ask Noxys for routine tuning. Do not merge without owner approval, CI and coordination.

The user asked to upload more implementation-ready information so Claude can work. This issue records confirmed decisions and clearly marks proposals/remaining open questions; no code merged, no new unrelated canon approved.

---
_Moved from the private archive (originally #14, opened 2026-12-19)._

---
_Generated by [Claude Code](https://claude.ai/code)_