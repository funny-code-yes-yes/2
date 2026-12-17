# Harder Than Hardcore HTHv0.2.22 (Prototype)

NeoForge 1.21.1 · Java 21. The core feature set is in place; this release begins focused bug-fixing and refinement.

This is a separate NeoForge port; the repository root remains the Forge 1.20.1 project. It targets Minecraft 1.21.1, NeoForge 21.1.268, and Java 21.

Build from this directory with `gradle test build`. The mod jar is written to `build/libs/`.

The port carries the root project's mob scaling, retreat/reinforcement, digging and route-opening, spider web, animal retaliation/panic, golem, looting, theft, and drop behaviors. Nether-hostile piglins, piglin brutes, hoglins, blazes, ghasts, magma cubes, and wither skeletons dynamically scale to nearby player gear and difficulty in the Nether only. Piglins use gold armor only, with player-gear-based enchantment scaling; zombified piglins are left entirely vanilla. When a pickaxe-wielding zombie cannot reach a player, it mines nearby eligible blocks using vanilla break progress, including tool speed, hardness, correct-tool status, Efficiency, Haste/Conduit Power, Mining Fatigue, water/Aqua Affinity, and airborne penalties. Each block is within a 4.5-block reach. Shovel zombies build toward elevated players with a limited supply of eight dirt, placing sequential one-block steps ahead of themselves and climbing each step before placing the next. Shovel zombies use an individual goal to place and climb up to eight dirt steps toward elevated targets; only their remaining block count is persisted. Shovel zombies do not mine; pickaxe zombies only mine and never build. Pickaxe zombies acquire hidden players through walls within the same 22-block range. Melee mobs can attack within 2.5 blocks of entity reach (half a block shorter than player reach); nearby mobs jump toward elevated targets or when blocked while pursuing them. Villagers refuse to trade for five minutes after a player steals or kills an iron golem. Zombies, creepers, and skeletons have a 1% chance of receiving one infinite beneficial effect; this scales to 3% when a nearby player wears full netherite armor. Spiders web players only within 4.5 blocks, and those webs remain until broken.

Newly generated armor has a 20% chance to receive a mob-family trim; its material is selected from all nine standard trim materials, with a 5% chance of netherite. Skeletons use vanilla bows; the mod does not add crossbows.

## 0.2.22 changes
- Shovel bridging and pursuit now run from one per-zombie goal with transient state held in goal fields and only the block budget persisted.
- Shovel zombies place and climb dirt steps toward elevated targets; village placement and wood-stripping protections remain unchanged.

## 0.2.21 changes
- Shovel zombies jump toward elevated or blocked targets instead of placing blocks.
- Breaking player-placed blocks inside village structures is exempt; stripping generated village wood counts as an offense.

## 0.2.20 changes
- Shovel zombies now walk and jump onto each dirt step they place, instead of being pulled away by their attack AI.

## 0.2.19 changes
- Shovel zombies use one-step-at-a-time bridging and resume vanilla pursuit instead of navigating to custom step waypoints.

## 0.2.18 changes
- Common hostile mobs open wooden doors and trapdoors in their line of pursuit.

## 0.2.17 changes
- Hostile-mob morale behavior now also evaluates non-spectator creative players.

## 0.2.16 changes
- Zombies now test navigation with crawl dimensions when their standing-height route cannot reach the target.
- Primed TNT and swelling creepers trigger nearby mob panic independently of nearby players' gamemodes.

## 0.2.15 changes
- The zombie renderer now applies the player's horizontal body rotation and downward/forward offset while crawling.

## 0.2.14 changes
- Shovel zombies keep working toward an active stair step even after it creates a reachable path; waypoint recovery and jumps are throttled to avoid repeated movement resets.

## 0.2.13 changes
- Crawling zombies now use the player-style crawling arm stroke and leg kick animation.

## 0.2.12 changes
- Skeletons with bows or crossbows back away from targeted players at close range, using the same retreat distances and restrained horizontal steering as blazes.

## 0.2.11 changes
- Adult zombies crawl through one-block-high gaps when a target is beyond or they are already inside the gap.

## 0.2.10 changes
- Ferns and buttons no longer count as village property when broken, including inside village structures.

## 0.2.9 changes
- Villager standing relaxes one stage at a time: Exiled (5 min) -> Dissonant (1 min 30 s) -> Waning (60 s) -> Neutral, instead of dropping straight to neutral.
- Hitting an adult villager now sets standing straight to Dissonant (a second hit while Dissonant exiles you; baby or lethal hits still exile immediately).

## 0.2.8 fixes
- Stolen gear now really always drops from a looter (drop chance 2.0, not 1.0); previously it was lost if the looter died to anything but a player.
- Wither skeleton bow roll happens once per mob instead of on every chunk reload (which slowly turned enchanted swords into bows).
- Villager warning prices no longer compound every refresh toward 64 emeralds; reputation discounts now lower prices (they raised them) and round up to at least 1.
- No reputation is earned from emeralds spent at warning or hostile prices; emeralds spent are no longer double counted.
- The final villager warning now shows a message; sleep denial and "vandals" refusal are translatable.
- Armed enforcer villagers no longer drop their borrowed weapons.
- Creative players breaking a tracked block clear its player-placed record.
- Multiplayer: a zombie digging or building toward one player is no longer reset by another nearby player.
- Iron golem standoff: backs away to a validated position about 4.5 blocks away, then stays still until a melee-range path is confirmed. Vanilla target goals cannot interrupt the retreat or hold; the standoff still ends if the player disengages beyond 10 blocks and yields to village retaliation.
- Hurt skeletons' soul-terrain search is bounded (radius 40, few path queries, longer back-off) to stop lag spikes.
- Mod drops have a pickup delay like vanilla drops.

## 1.6.51 crash fix

- Fixed a server tick crash when a villager's melee attack triggers player-death cleanup during the retaliation update.
- Villager attack updates now iterate a stable snapshot and re-check tracking entries after event callbacks, preventing nested cleanup from invalidating the active map iteration.

- Shovel zombies retain an active stair or pillar build until they actually reach the new step; stair placement now searches nearby forward cells and handles one-block elevation changes.
- Only armorers, toolsmiths, weaponsmiths, masons, fletchers, leatherworkers, and butchers become village enforcers. Other professions ignore hostile village standing.
- Masons use iron pickaxes; toolsmiths and weaponsmiths use iron swords; fletchers use bows; armorers and butchers use iron axes; leatherworkers use wooden swords.
- Village retaliation suspends in creative/spectator mode and resumes in survival while the hostile standing remains active.
- Griefing warning surcharges are now +2 emeralds at the first warning and +4 at the final warning.
- Hostile village status now says that the village hunts you for your crimes. Bed feedback is protected from the periodic hostile status action-bar message.

- Hostile group checks use a 16-block horizontal by 12-block vertical range; isolated mobs can retreat, while grouped hostiles stand and fight.
- Hostiles with at least 7 armor points only flee when low on health; being in a group still prevents fleeing.
- Regular and trial-spawner mobs do not receive added armor, weapons, or weapon-damage scaling.
- Fleeing creepers ignite when attacked.
- All adult villagers defend their village during hostile standing, while profession determines their weapon; baby villagers do not join combat.
- Village-angered iron golems retain their player target and are not diverted into the unreachable-target standoff behavior.
- The villager trade-refusal action-bar message stays visible for five seconds and is no longer immediately replaced by the hostile cooldown status.

- Zombies and creepers no longer treat a reachable player as unreachable just because a wall blocks line of sight. This stops pickaxe zombies tunnelling, shovel zombies pillaring and creepers breaching dirt walls when a normal walking path exists. Creepers now only breach when they really cannot walk to the player.
- Shovel zombies pillar like a player: they jump, then place the dirt under their feet (with the dirt placement sound) instead of being teleported up a block. Staircase steps also play the placement sound.
- Pickaxe zombies stop at the first block in their way that their tool cannot break (wrong tool tier, unbreakable, or not diggable) instead of mining unrelated blocks behind it, and no longer dig obsidian or ores with a pick that cannot harvest them.
- Gold-protected players are only ignored by Nether piglins until they attack one; a piglin you hit (and the piglins within 16 blocks) may then retaliate for 30 seconds.
- Iron golems: hitting a village golem now follows the normal warning steps and only killing one is an immediate offence. Player-built golems and golems with no village around them no longer affect villager standing or trading. The five-minute trade refusal applies on a kill only.
- Leaving the End by the exit portal no longer wipes village standing (it still resets on death).
- Chests only count as one offence per click (main hand), and block breaking is much cheaper: the village property checks (structure lookup and villager/golem searches) are skipped for blocks that could never be village property, and saved placement data is only rewritten when it actually changes.
- Village status/golem checks skip players who have no standing, instead of looking up the village around every player every few ticks.
- Hostile-mob morale checks skip the neighbour search for healthy mobs that have nothing to fear, which helps near mob farms.
- Cows and horses retaliate from 2.5 blocks instead of 3.
- Memory/state hygiene: all transient AI and village state is cleared when the server stops (no leakage between singleplayer worlds), stale enforcer return orders expire, and a few never-cleaned maps are now pruned.

## 1.6.0 changes

- Hostile standing displays a red, continuously refreshed village-specific action-bar notice with the exact remaining time while the player is in that village.
- Grass, tall grass, grass blocks, dirt, and poppies no longer trigger village griefing penalties, even inside generated village structures.
- Village warnings now stop displaying as soon as the player leaves the village they apply to.
- Armorers and masons wield iron axes, and newly employed enforcers join an active village pursuit without needing another offense to trigger it.
- Reviewed village standing expiry and warning behavior for cross-village leakage; hostile status and temporary warning messages remain scoped to their village.

## 1.5.10 changes

- Village block protection recognizes generated village structure pieces directly while keeping crops and natural trees exempt.
- Village enforcers are tracked separately for each village, return home after eviction, and resume the chase only if the player re-enters that village within five minutes.
- Hostile fletchers use bows at range, and baby zombies receive armor scaling without weapon or tool scaling.
- Nether gold protection applies to Piglins, Piglin Brutes, and Zombified Piglins; equipment checks are cached between scheduled updates.

## 1.5.3 changes

- Village crops and their harvest products are free to take without villager-standing penalties.
- Villager standing now clears on player death. Otherwise, hostile standing decays through final warning, first warning, and then normal.

## 1.5.4 changes

- Non-lethal village griefing now gives a first warning and a separate final warning before hostility; warning text is shorter and stays visible for five seconds.
- During hostile standing, nearby villagers retry the vanilla golem-spawn routine every 50 ticks instead of relying only on its normal panic cadence. Vanilla sleep, villager-count, golem-presence, and spawn-placement checks still apply.
- Armorer, toolsmith, and weaponsmith villagers pursue hostile players with iron swords while the hostile standing lasts.
- Natural tree logs near villages are excluded from griefing detection; constructed wooden village blocks remain protected.
- Sweat particles now use Minecraft's vanilla water-splash sprites instead of the custom texture.
- Hostile standing cools to a final warning after five minutes, then a first warning after ten more minutes, before returning to normal after another ten minutes.

## 1.5.5 changes

- Hostile armorers now wield iron axes; hostile toolsmiths and weaponsmiths continue to use iron swords.
- Villager storage blocks now trigger theft consequences when broken or looted within 32 blocks of a resident or iron golem.

## 1.5.6 changes

- Villager warnings now address general misconduct, including attacks on villagers, rather than only village damage.

## 1.5.7 changes

- Iron golems cancel their unreachable-target standoff and actively pursue a player who has just attacked them.

## 1.5.8 changes

- Hostile armorers, toolsmiths, weaponsmiths, masons, and leatherworkers chase players up to 64 blocks from the village, return afterward, and repeat the chase only for that same village if the player re-enters within five minutes. Armorers and masons use iron axes; leatherworkers use stone swords.

## 1.5.9 changes

- Nether Piglins, Piglin Brutes, and Zombified Piglins scale against gold armor and its enchantments only. Nether Piglins ignore players wearing any gold armor or Netherite armor, or holding a gold item in the offhand.

## 1.5.10 changes

- Village block protection now recognizes generated village structure pieces directly, making griefing detection consistent across block types and resident movement while keeping crops and natural trees exempt.
- Village enforcers are tracked separately for each generated village, persist while pursuing, return toward their own village after an eviction, and resume the chase if the player re-enters that village within five minutes.
- Villager standing and trade warnings are scoped to each village and dimension; warning trade surcharges are restored when the menu closes instead of accumulating across openings.
- Hostile fletchers use bows at range, and baby zombies receive armor scaling without weapon or tool scaling.
- Gold-offhand protection now applies to Nether Piglins, Piglin Brutes, and Zombified Piglins. Equipment checks are cached between scheduled updates rather than recalculated for every target change.

## 1.4.1 changes

- Fleeing mobs drop their target and re-path every tick, so vanilla attack goals can no longer pull them back; the flee point follows the threat and falls back to a straight-line run when cornered.
- Only actively afraid zombies and skeletons (low health or unarmored loners facing full diamond/netherite) randomly call for help, at most twice per scare and never into a crowd. Allies appear 5-8 blocks away with a witch-particle summoning beam, poof clouds and a summon sound.
- Shovel zombies keep walking onto each placed block every tick, tunnel a staircase up through diggable terrain when the player is higher, and cache their reachability check instead of pathfinding every tick.
- Iron golems only back away from targets they genuinely cannot reach (needs three consecutive checks), pick a validated walkable retreat spot, hold there, and resume as soon as the target is reachable again. Ledge descents reuse a cached plan.
- Armor tiers: diamond is rarer for common hostile mobs (players scoring 18-24: 15% chain / 70% iron / 15% diamond; 24+: 10% chain / 55% iron / 35% diamond).
- Restored clearing of stale pickaxe progress and moved attribute modifier IDs into the `reactive_mobs` namespace.

## 1.4.2 changes

- Zombie shields: a zombie now lowers its shield whenever it loses its target (fleeing, climbing, wandering), raises it inside 6 blocks and only lowers beyond 8 so it does not flicker, and an axe only disables a shield that is genuinely blocking, with the vanilla shield-break sound and effect. The old client-side pose hook was removed: it ran before the model animated, so vanilla overwrote it every frame; a visible blocking pose needs a mixin.
- Shovel zombies: partial paths that end within striking distance count as reachable (zombies no longer start building on flat ground), a step they cannot reach within 3 seconds is recycled and a different neighbouring block is tried, and placing dirt plays the block sound.

## 1.4.4 changes

- Zombie shield disabling now follows a vanilla blocked axe-hit: missed/invalid attacks do not disable it, and the shield must have been up for five ticks. A qualifying axe hit disables it for the vanilla five-second duration.
- Shovel zombies retain player-like bridging: they build up one block at a time toward elevated players, then bridge horizontally. Stale steps requiring a two-block jump are rejected and unreachable temporary dirt is recycled.
- Fleeing zombies and skeletons now have a 5% reinforcement chance per eligible roll, down from 30%; existing call limits remain unchanged.
- Mobs no longer acquire creative or spectator players as targets, and existing targets are cleared when a player enters either mode.
- Zombie shields remain raised through brief target or line-of-sight interruptions, lower when the threat is gone or the zombie flees, and use vanilla shield wear/block feedback without the default zombie hurt sound.

## 1.4.5 changes

- Shovel zombies no longer bridge upward or place dirt; shovel and pickaxe zombies share the same obstruction-mining behavior, with shovels limited to dirt, sand, gravel, clay, and similar shovel blocks. Pickaxe zombies can acquire hidden players through walls, but only within their 22-block digging range.
- Mobs jump to pursue nearby targets one block above them.
- Players who steal or kill an iron golem are refused villager trades for five minutes.
- Zombies, creepers, and skeletons can rarely spawn with one infinite Fire Resistance, Speed I/II, Jump Boost I/II, or Regeneration I/II effect; the chance scales from 1% to 3% with nearby player gear score.

## 1.4.6 changes

- Melee mobs can attack players within 2.5 blocks of entity reach (half a block shorter than player reach), with a cooldown and normal line-of-sight requirements.
- Mobs jump toward elevated targets or when blocked/stuck while pursuing nearby targets.
- Lone-mob flee checks now look for other hostiles within 12 blocks horizontally and 10 vertically.
- Zombie shield block and disable feedback now explicitly play the vanilla shield sounds.

## 1.4.7 changes

- Pickaxe and shovel zombies now mine toward both the torso and eyes of elevated players, and pickaxes recognize vanilla pickaxe-mineable blocks so raised targets behind stone variants and ores are not ignored.

## 1.4.8 changes

- Skeletons and strays back away from targeted players within 4.5 blocks, then resume ranged combat after creating distance.
- Common vanilla hostiles no longer target or damage one another; piglin factions and boss mobs retain their vanilla behavior. Their knockback resistance is reset to zero so player hits give them normal knockback.
- Fleeing mobs emit a light villager-style angry/panic particle effect.
- Pickaxe zombies can use up to eight dirt blocks to build a short staircase toward a nearby elevated player; mining replenishes their block supply. Shovel zombies remain miners and do not bridge.

## 1.4.9 changes

- Shovel zombies build toward elevated players using a shared lifetime supply of up to eight dirt blocks: vertical noob poles when close to directly underneath, or staircases when the player is offset. Shovel zombies do not mine; pickaxe zombies only mine obstructions toward players and never build.
- Skeletons and strays use their vanilla combat behavior again; the custom close-range retreat goal has been removed.

## 1.5.0 changes

- Nearby boats suppress custom pursuit jumps, preserving vanilla boat traps; fleeing mobs stop their flee routine once they are riding in a boat.
- Hostile Endermen crouch into two-block-high gaps by shrinking their collision height and restore their normal height after leaving the gap.
- Crouching Endermen use a player-like forward lean and limb offsets after vanilla's Enderman animation resets the crouch pose.
- Fleeing hostiles cannot reacquire targets or use the extended melee attack; Piglin and Hoglin attack memories are cleared while they flee.
- Low-health loner hostiles flee even when armored, while full iron armor (15 armor points) resists high-armor-player fear. Groups, healing, reinforcements, losing the triggering player's full diamond/netherite armor, or that player leaving the 32-block area end the flee episode.
- Fleeing hostiles shake and emit villager-style alarm particles and custom blue sweat-drop particles.
- Rare infinite effects are restricted to hostile zombies, skeletons, and creepers; stale copies are removed from players on respawn.
- The custom sweat particle uses its own atlas texture and the 1.21.1 particle texture identifier format.
- Shovel zombies build faster with higher-speed shovels; the placement cooldown scales inversely with the shovel's vanilla dirt-mining speed.
- Once a shovel zombie reaches melee range, stale staircase navigation is cleared and vanilla combat pursuit takes over immediately.
- Breaking naturally generated bells and beds triggers village theft consequences; breaking naturally generated logs, planks, and other wooden building blocks does too when villagers or iron golems are within 16 blocks.
- Villager standing has three stages: a first village-property grievance warns the player for ten minutes and adds one item to each villager trade's first cost; another grievance during that warning escalates to five minutes of trade refusal and up to one minute of golem anger. Accessing village storage or killing a villager or golem escalates immediately. After five hostile minutes, standing drops to warned for ten minutes before returning to normal; all standing resets on player death. Village crops are free to harvest.

## 1.4.3 changes

- Zombie and husk shields now look and behave like a player's shield. A client-side renderer and model (`ShieldZombieRenderer`, `ShieldZombieModel`) re-apply the vanilla BLOCK arm pose after the zombie arm animation, which is what was overwriting it before. Blocked hits of 3 or more damage wear the shield down exactly like a player's (1 + floor(damage), arrows that pierce and shield-bypassing damage excluded), and the axe-disable facing check uses the head direction like vanilla. Only plain zombies and husks spawn with shields, since those are the models with the pose.
- Shovel zombies hold their position on the staircase between blocks (vanilla attack and stroll goals used to walk them off it), always follow a placed or tunnelled step until they stand on it, and fall back to vanilla pathing for a moment when nothing is buildable.
- Armor tiers are slightly stronger: more gold/chain/iron at every score band and an 8-point higher slot chance curve (0.20 + 0.016 per score point, capped at 0.75).


## 1.6.6 changes
- Village warnings use more hostile wording: the first warning says villagers have marked the player as an enemy, and the final warning threatens a village-wide hunt.
- Leatherworker enforcers now wield wooden axes instead of wooden swords.
- Toolsmith enforcers explicitly wield iron swords.


## 1.6.7 fixes
- Golems no longer freeze after reaching a standoff position; ordinary navigation resumes while their target remains active.
- Player-death cleanup now clears golem standoff records and related movement state, preventing retaliation from carrying over after respawn.
- Tool-using zombies yield digging and shovel-building behavior when a visible player is already within melee range.
- Village warnings are shorter and less extreme while retaining a hostile edge.


## 1.6.61 fixes
- Shovel zombies now treat incomplete navigation paths as unreachable even when the partial path ends close to the player; they stop building only when a complete path exists or they can attack with line of sight.
- Added regression coverage for partial paths, complete paths, and melee-range exceptions.
- Updated both warning messages, hostile status timer, and trade-refusal timer to the requested wording.


## 1.6.62 fixes
- Damaging a baby villager now immediately makes the village hostile, while baby villagers remain excluded from combat/enforcer behavior.
- Adult-villager hits retain the normal one-offense progression: first warning, final warning, then hostility; lethal hits remain immediate.
- Iron golem retaliation now lasts for the full village-hostility window instead of expiring after one minute.


## 1.6.7 release
- First village warning: Villagers warn you of your actions, quit griefing us.
- Hostile village status: Villagers want you gone for (%s), retaining the live remaining-time placeholder.
- Includes the 1.6.62 baby-villager immediate-hostility and full-duration iron-golem retaliation fixes.


## 1.6.71 stability and verification release
- Retains the 1.6.7 gameplay behavior; no speculative mob-AI changes were added without an observed in-game bug report.
- Adds source-patching checks for release metadata, localization JSON, warning text, and the hostile-status timer placeholder.
- Preserves regression coverage for shovel-zombie path handling, golem standoffs/melee handoff, baby-villager hostility, and full-duration golem retaliation.


## 0.1.16 piglin gold-tool behavior
- Normal piglins and piglin brutes can spawn with golden pickaxes or golden axes; zombified piglins are excluded. Golden shovels are never assigned.
- Piglins use their golden pickaxes and axes to mine matching obstructions while pursuing players; the offhand gold items apply distance-based detection-radius reductions rather than blanket immunity.
- Any block position belonging to a Bastion Remnant structure piece is protected from piglin mining, regardless of its block material, including blackstone, basalt, and other bastion building blocks.
- Added regression coverage for piglin eligibility, tool selection, tool-mineable block categories, and block-breaking protection conditions.


## 0.1.16 follow-up fixes
- Piglin pickaxes mine pickaxe-mineable obstructions when navigation has an alternate route, rather than only when the pathfinder reports no route.
- Offhand gold nuggets or any armor item reduce Piglin detection radius by 3 blocks; an offhand gold ingot halves it.
- Shovel zombies use one-block dirt steps ahead of themselves and climb them sequentially; the unreliable jump-timed pillar routine is removed.
- Villager hits advance directly to the second warning; hitting a village iron golem triggers hostility.
- Nether scaling excludes Zombified Piglins, uses gold-only armor for Piglins, and scales Piglin armor enchantments and tools from player gear score.
- Equipment scaling applies to Creative players; Spectators remain excluded.

## 0.1.17
- Endermen and Wither Skeletons crouch through two-block gaps, move more slowly while crouched, and restore their normal pose and speed after clearing the gap.
- Wither Skeleton crouching has a visible model animation.
- Blazes retreat from nearby targets while retaining their ranged attack behavior.
- Piglin and zombie pickaxe mining aims at a player's lower body as well as their center, improving downward tunneling.
- Spider cobweb placement range reduced from 6 to 4.5 blocks.

## 0.1.18
- Wither Skeletons no longer receive mod-generated armor. Their equipment scaling is weapon-only.
- Wither Skeletons have a 15% chance to spawn with a bow instead of their usual stone sword; weapon enchantment scaling applies to either weapon.

## 0.1.19
- Piglins holding golden pickaxes or axes now acquire an occluded player through their Brain attack-target memory, allowing their existing obstruction-mining routine to run.
- Blaze retreat uses continuous post-AI steering with distance hysteresis and a wall-avoidance fallback, rather than occasional navigation path requests. Their ranged attack AI is left active.

## 0.1.20
- Piglins are more likely to spawn with golden axes than golden pickaxes (65% axes, 35% pickaxes).
- Custom Piglin tool-targeting respects vanilla gold-armor protection unless that Piglin has been provoked.
- Nearby Piglin retaliation toward a player is cleared on that player's death, preventing provocation from carrying into a respawn.
- Updated village warning and hostile-status wording.

## 0.1.21
- Removed the custom Piglin mining/through-wall targeting behavior entirely; Piglins use vanilla targeting again. Piglins can spawn with golden swords or axes; swords are selected 85% of the time when the mod assigns a gold weapon.
- Reduced Blaze retreat acceleration and capped horizontal retreat speed at 0.22 blocks per tick, close to vanilla skeleton movement pace.
- Removed the mod-added target-jump behavior from Iron Golems; their vanilla navigation remains in control.

## 0.1.22
- Revised the first and final villager griefing warnings and the hostile-village status message.

## 0.1.23
- Breaking flowers, torches, or fence blocks no longer counts as village-property theft or increases villager hostility.
- Changed the trade refusal message to: Villagers haven't forgiven you yet, wait a few minutes.

## 0.1.24
- Hostile village enforcers wake and defend themselves at night when their HOME bed is missing, invalid, or in another dimension.
- Iron Golems are excluded from the mod's extra melee-reach attack routine and use their vanilla melee reach; the separate unreachable-target back-off/standoff behavior remains.
- Flint-and-steel fire deaths remain unchanged; no extra player-attribution rule was added.


## 0.1.25
- Villager standing now relaxes one stage at a time instead of resetting to neutral: Exiled (5 minutes) -> Dissonant (1 minute 30 seconds) -> Waning (60 seconds) -> Neutral. Hitting an adult villager sets standing straight to Dissonant; hitting again while Dissonant exiles you. Baby and lethal hits still exile immediately.
- Village enforcers no longer wake because a player is hostile. At night, an enforcer without a usable home bed retaliates against a player who personally attacks it, regardless of village-standing state.
- Hostile villagers, zombies, and Piglins use a slowed swimming/crawling pose to fit through one-block tunnels while pursuing a player.


## 0.1.26
- Restores hostile-village eviction and re-entry tracking. Enforcers are registered for village tracking and return-home behavior, but no longer receive village-wide attack targets.


## 0.1.27
- Removes the experimental one-block crawling feature for villagers, zombies, and Piglins; their normal movement and animations are restored.
- Fixes hostile-standing golems being excluded from the unreachable-target standoff. Golems back away about 4.5 blocks, then remain stationary without repeated micro-movement until the player moves at least 2.5 blocks from the position that triggered the standoff.
- Keeps the countdown visible continuously during the initial warning and hostile periods instead of suppressing it behind temporary action-bar notices.
- Village enforcers remain self-defensive only when personally attacked under the existing night/no-usable-bed condition; they do not initiate village-wide attacks.


## 0.1.29
- Golem standoffs now recheck player reachability every 10 ticks without issuing movement commands during the wait.
- If the player changes the terrain so a valid path becomes available (for example, breaking the top block of a three-block pillar), the golem immediately leaves the standoff and resumes normal pursuit.
- The golem remains stationary while the player is still unreachable; the periodic path checks do not restart navigation or cause micro-movement.


## 0.1.30
- Restores hostile-village enforcer attacks while village standing is HOSTILE. Profession weapons are used (including an iron axe for butchers); enforcers stop pursuing and return to normal when standing is no longer hostile or the player leaves the village.
- Sleeping enforcers are skipped and are never woken to join a hostile-village assault.
- Awake enforcers retaliate against common hostile mobs that actually damage them, using their profession weapon. This self-defense lasts up to 10 seconds and ends early if the attacker dies, moves far away, or the enforcer dies. They then return to normal behavior.
- Fletcher enforcers use their bow against hostile mobs as well as players.


## 0.1.31
- Fixes hostile-village enforcers failing to activate when a player's hostile standing survives a server/world reload but the temporary eviction tracker does not. The tracker and enforcer roster are rebuilt when the player is next detected inside the hostile village.
- Enforcers remain part of the hostile pursuit after changing professions. Villagers who newly take an enforcer profession while the village is hostile are registered on the regular village update.


## 0.1.32
- Warning trade penalties now remain active for the entire 60-second warning stage, rather than being undone when the trading screen closes or after the initial interaction.
- First warning multiplies villager trade input prices by 2; the second warning multiplies them by 4. The correct multiplier is maintained while a merchant screen is open, including after trades, and original special-price adjustments are restored when the warning ends or the screen closes.


## 0.1.33
- Restores the original hostile-village update ordering: hostile-standing recovery and enforcer roster reconstruction run before the enforcer combat processor. This ensures a hostile village recovered after a reload can activate its enforcers in the same server tick.
- Rebuilds the enforcer assault roster through the same start routine when a suspended hostile-village state resumes or the player re-enters during the permitted re-entry window.
- Preserves roster membership after an enforcer changes profession, and preserves the rule that sleeping enforcers are not woken to join the assault.


## 0.1.34
- On player death, village golems registered as angry toward that player now clear their vanilla persistent anger, target, and navigation. This prevents vanilla anger memory from reacquiring the player after respawn.
- Iron-golem anti-farming standoffs now require both sides of the reachability condition: the player must have unobstructed line of sight and be within normal 3-block survival melee reach of the golem, while the golem's best path endpoint must remain outside its tighter melee reach.
- Tightens the golem path-endpoint melee threshold from 2.5 blocks to 1.5 blocks horizontally/vertically, so elevated or obstructed safe-hit positions are not incorrectly treated as reachable. The existing 4.5-block retreat and stationary wait behavior remain unchanged.


## 0.1.35
- Broadens enforcer self-defense from the Monster base class to all hostile mobs implementing Minecraft's Enemy interface, including hostile mob types outside the Monster inheritance branch.
- Keeps the response damage-triggered: an awake enforcer retaliates against the hostile mob that actually hit it, pursues it for up to 10 seconds, and returns to normal when the threat dies, leaves the area, or the defense expires.
- Sleeping enforcers are still not woken. Existing village-wide player assaults and player self-defense retain priority and are not overwritten by mob-defense targeting.


## 0.1.36
- Prevents enforcers' vanilla villager panic/avoid behavior from overriding their combat pursuit. Before pursuing a hostile mob or an attacked player, enforcers clear the AVOID_TARGET memory and return to the combat-capable idle activity, then reassert their attack target and navigation.
- Keeps the change limited to enforcer combat; ordinary villagers retain their normal fleeing behavior.


## 0.1.37
- Iron golems enrolled in village hostility continuously reacquire their assigned player target for the full five-minute hostile timer, even after the player leaves the village. They stop only when the timer expires or the player dies/becomes an invalid target; player-death cleanup still clears their anger.
- Enforcer enrollment now refreshes every tick during the hostile phase, including after the player crosses the village boundary. Newly qualifying villagers immediately join the assault, and existing enforcers continue pursuing instead of being sent home when the player exits the village. The hostile timer ending or player death still ends the assault.
- Red hostile/warning status action-bar updates now yield while a reserved bed or villager-interaction notice is active, preventing the red timer from overwriting the white interaction message.


## 0.1.38
- Enforcers stop pursuing when the player leaves the village boundary. They stop attacking, return toward the village, and can resume the assault if the player re-enters during the existing five-minute re-entry window. Newly qualified enforcers join only while the player is inside the village.
- Iron-golem standoffs now have a 15-second retry lockout after the player moves away and breaks the standoff, or after the golem confirms a reachable path. This prevents rapid target clearing/reacquisition loops when a player uses a raised bridge and returns to the same position. During the lockout, the golem retains normal target pursuit instead of repeatedly entering the custom back-away state.


## 0.1.39
- Enforcers now proactively scan for nearby hostile mobs and engage the nearest valid target within 16 blocks. They no longer need to be struck first before defending the village.
- Enforcers pursue and fight using their existing profession-based weapons and combat behavior. The existing 10-second defense window refreshes while a hostile remains nearby.
- Sleeping enforcers are not awakened, and active player-directed village assaults or self-defense retain priority over hostile-mob defense.


## 0.1.51
- Narrows proactive enforcer defense to the zombie family within 16 blocks: zombies, husks, drowned, and zombie villagers. Other hostile mobs are no longer proactively selected by this scan.
- Prevents survival/adventure players from sleeping in a village where their standing is currently hostile. The denial message is: "You may not rest now; you're being exiled."
- Creative and spectator players are unaffected, and hostility in one village does not prevent sleeping in a different village.


## 0.1.51 iron-golem standoff rewrite
- Reworked retreat destination validation so a golem only backs away to a reachable position that actually increases its distance from the player.
- A path that cannot reach its target is now treated as genuinely unreachable.
- Retreat completion uses full 3D distance; failed navigation aborts the standoff and restores pursuit instead of making the golem hold position without backing away.
- The 15-second retry lockout now survives the cleanup path after the player moves, preventing rapid back-away/reacquire loops when the player steps off and returns to a bridge.


## 0.1.51 action-bar feedback fix
- Hostile-village bed denial now uses the action bar instead of sending the message into chat.
- Priority action-bar notices, including hostile villager trade refusals, reserve the action bar for 20 ticks (one second), then the normal hostile-standing status ticker can resume.


## 0.1.51 targeted fixes
- Iron-golem standoffs now survive player movement within the engagement radius. The retreat anchor and destination are recalculated rather than releasing the custom state into vanilla AI, preventing the raised-bridge step-away/return exploit.
- Endermen and wither skeletons now recognize open doors, open fence gates, and open trapdoors as traversable clearance when deciding to crouch through two-block gaps.
- Saplings are explicitly exempt from village-property theft checks, including saplings placed inside village structure bounds.
- Village warning and exile messages use the requested wording and display the remaining timer. Becoming hostile plays the vanilla raid-horn event, which selects one of its four horn variants.


## 0.1.51 message wording
- The hostile-village message now reads: “Villagers are exiling you, leave or wait (time)”.


## 0.1.51 village fixes
- Leaves, like saplings, are exempt from village-property theft checks, including inside village structure bounds.
- Villagers recover 1 health point every five seconds while sleeping.
- The exile raid horn is played at the player's position using the vanilla raid-horn sound event, which randomly selects among its four horn variants.
- If a village iron golem kills a player during an active hostile standing, that hostility survives the death/respawn. Golem targeting is rebuilt after respawn while the hostile timer remains active.


## 0.1.51 iron-golem retreat and village audio fixes
- Iron golems no longer abandon a retreat after repeated failed navigation attempts. They keep retrying and periodically seek an alternate reachable retreat point.
- Village hostility uses a dedicated registered Reactive Mobs sound event in `assets/reactive_mobs/sounds.json`, which redirects to Minecraft's randomized raid-horn event.
- The horn is triggered only on the transition into hostility for a specific village; it does not replay on subsequent hostile ticks.


## 0.1.51 iron-golem AI recovery and standoff overhaul
- Active hostile-village retaliation now has priority over the optional raised-bridge standoff. Village golems keep their assigned player target instead of having the retreat controller repeatedly clear it.
- Retreat destinations are scored by actual separation gain as well as route length and are rejected unless they move the golem at least one additional squared block away from the player.
- The standoff exits when its player becomes invalid, moves away, leaves engagement range, another threat takes priority, no safe replacement destination exists, or the golem can reach the player again.
- Failed paths are retried on a timer, replanned to at most two alternate destinations, and then abandoned in favor of normal pursuit. A path that remains active without movement is marked failed after two seconds.
- A standoff target UUID is saved on the golem. Live retreat state is retained during chunk unload; after a server restart, the target is restored once the golem and its player are loaded nearby.
- Added unit tests for village-target priority, retreat separation, player movement direction, and bounded retries.


## 0.1.51 golem retreat responsiveness and slower Blaze retreat
- Iron-golem standoffs now re-evaluate the player's position after roughly one block of movement instead of waiting for 2.5 blocks. Approaching or moving around the golem causes a fresh retreat calculation; moving away restores pursuit.
- Golem retreat candidates are now checked against the actual endpoint of the path, not just the requested destination, so a path that ends short is rejected unless that endpoint really increases separation.
- During retreat, the controller periodically reasserts its navigation route because normal AI goals can replace a path. Stuck detection now measures movement toward the retreat destination, not just any movement.
- Blaze retreat acceleration is reduced to 0.012/0.009/0.006 by distance, horizontal speed is capped at 0.10 blocks per tick, and vertical retreat is capped at +0.10/-0.08. The ranged attack behavior remains active.
- When a Blaze reaches the retreat end distance, remaining horizontal momentum is damped so it stops carrying its retreat speed onward.
- Added policy tests covering responsive golem repositioning and the slower Blaze speed limits.


## 0.1.51 golem retreat and Blaze movement
- Golem retreat selection now stores and follows the exact path endpoint that passed pathfinding validation, rather than the original candidate block. This prevents the retreat state from tracking a point navigation never intended to reach.
- The planner accepts moderately longer paths for uneven terrain. Periodic route reissues, retries, player repositioning, and alternate retreats all use freshly validated paths to the stored endpoint.
- Blaze retreat is modestly faster: horizontal speed cap rises from 0.10 to 0.12 blocks/tick, with a small increase to distance-based acceleration and vertical steering.


## 0.1.53 anti-cheese and audio cleanup
- Removes the hostile-villager ambient pitch adjustment completely. Villager ambient sounds now remain at their normal vanilla pitch; no replacement tone is applied.
- Replaces the previous golem retreat/reposition heuristic with a two-phase RETREAT/HOLD controller. The golem retreats to a path-validated endpoint that is demonstrably outside the player's melee reach, then holds that position.
- Player movement alone no longer releases, restarts, or redirects the standoff. A golem only resumes normal pursuit after the player genuinely disengages beyond 10 blocks, so a small step away and return cannot toggle it back into vanilla pursuit. If the player approaches again while the golem still cannot reach them, it recalculates a safe retreat even before taking another hit.
- A direct player hit while the golem cannot reach the player starts anti-cheese immediately. A hit during HOLD can cause one fresh retreat, preventing the player from simply walking up to the stationary golem and resuming the same exploit.
- Failed retreat planning now results in a controlled HOLD instead of abandoning anti-cheese and falling back to the default AI. Village-directed retaliation and other combat targets retain priority.
- The standoff exits only after three consecutive checks confirm a reachable melee path, the player fully disengages beyond 10 blocks, the target becomes invalid, or village retaliation takes priority. The persistent marker is rebuilt after chunk reloads and server restarts.


## 0.1.53 villager sleep and recovery
- Restores vanilla villager sleep scheduling. Hostile-village enforcer pursuit and proactive zombie defense yield from the vanilla REST schedule (starting at the normal evening rest transition), clear only mod-owned targets/routes, and resume after dawn. Returning enforcers also stop their artificial village-center route during rest so vanilla bed-seeking can run.
- Removes repeated forced Brain activity changes to IDLE from combat loops; villagers retain their normal schedule and bed behavior.
- Sleeping villagers receive a direct Regeneration II status effect with visible particles and an effect icon. The effect is refreshed while they are asleep and removed when they wake; any pre-existing weaker Regeneration effect is preserved with its remaining duration adjusted for the time it was suspended.
- The effect is applied directly to each sleeping villager, not through a potion projectile, splash cloud, or area effect, so it cannot spread to other mobs.
