# OmniCombatCore

Modular Paper and Folia 1.21+ tactical combat engine combining six RPG combat systems into one plugin with zero external hard dependencies.

## Included Modules

1. **Elemental Affinity (`affinity`)**: Five-element matchup matrix (`FIRE`, `WATER`, `EARTH`, `AIR`, `NEUTRAL`) scaling melee and projectile damage with directional particle feedback.
2. **Combat Stances (`stances`)**: Swappable tactical stances (`BERSERKER`, `GUARDIAN`, `TEMPEST`, `BALANCED`) with cooldowns, persistent `NamespacedKey` attribute modifiers (attack damage, move speed, knockback resistance), and incoming damage reduction.
3. **Combo Momentum (`momentum`)**: Hit-driven momentum meter (`0-100`) climbing across Tiers `1-5` on consecutive hits and decaying on idle or incoming damage, with escalating damage and speed bonuses plus a live ActionBar HUD.
4. **Stacking Hex Curses (`hex-curses`)**: Apply stacking `BLEED`, `WEAKEN`, and `MARK` curses with expiry timers, periodic Bleed ticks on Folia entity schedulers, and a consumable Cleanse Draught item.
5. **Combat Power (`combat-power`)**: Weighted Gear Score calculator reading equipped armor, toughness, weapon damage, enchantments, Star-Force PDC tags, and max health, exposed through PlaceholderAPI (`omnicombat`).
6. **Killstreak Tracker (`killstreak`)**: Tracks current and best killstreaks with anti-farm cooldowns, milestone broadcasts, optional Vault/command rewards, and async YAML persistence.

## Commands

- `/combat` (aliases: `/oc`, `/omnicombat`, `/stance`, `/affinity`): Open the Tactical Combat Hub GUI.
- `/combat affinity <FIRE|WATER|EARTH|AIR|NEUTRAL>`: Select your elemental affinity.
- `/combat stance <BERSERKER|GUARDIAN|TEMPEST|BALANCED>`: Switch your combat stance.
- `/combat cp [player]`: Show Combat Power breakdown.
- `/combat streak [player]`: Show current and best killstreak.
- `/combat cleanse`: Purge active hex curses (admin or via Cleanse Draught item).
- `/combat admin`: Open the Admin Control Panel GUI.
- `/combat toggle <module>`: Toggle any combat module at runtime.
- `/combat give draught`: Grant a Cleanse Draught item.
- `/combat setstreak <player> <count>`: Set a player's killstreak for testing.
- `/combat reload`: Reload `config.yml`.
- `/combat version`: Show current and latest plugin version.

## Placeholders (PlaceholderAPI - `omnicombat`)

- `%omnicombat_cp%`: Formatted Combat Power (e.g., `1,420`).
- `%omnicombat_cp_raw%`: Unformatted integer Combat Power.
- `%omnicombat_affinity%`: Active affinity display name.
- `%omnicombat_stance%`: Active stance display name.
- `%omnicombat_momentum%`: Current momentum points (`0-100`).
- `%omnicombat_momentum_tier%`: Active momentum tier (`0-5`).
- `%omnicombat_streak%`: Current killstreak.
- `%omnicombat_best_streak%`: Best recorded killstreak.
- `%omnicombat_hex_count%`: Total active hex stacks on the player.
- `%omnicombat_module_<key>%`: Returns `enabled` or `disabled`.

## Compatibility

- Paper, Purpur, and Folia `1.21` - `1.21.8` (Java 21).
- Works standalone; optionally hooks `PlaceholderAPI`, `Vault`, `MMOItems`, `MythicLib`, and `MythicMobs`.

## Building

```bash
./gradlew test assemble --no-daemon
```
