// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
package dev.raskol.classes.ability.passive;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;

import dev.raskol.classes.RaskolClasses;
import dev.raskol.classes.classsystem.PlayerClass;
import dev.raskol.classes.combat.CombatService;

/**
 * 1.11.4 (P1): Разбойник — «Отравленные клинки» + «Садизм».
 * 1.12.6: миграция PotionEffect POISON → школьный DoT NATURE (poison_passive).
 * 1.14.0 (Б7): procBonus читается из Spec2Service (proc-узлы деревьев),
 *         TalentService больше не используется.
 */
public final class RoguePassives extends BaseClassPassive {

    public RoguePassives(RaskolClasses plugin) {
        super(plugin);
    }

    @Override
    public PlayerClass playerClass() {
        return PlayerClass.ROGUE;
    }

    private String cfgS(String passiveId, String key, String def) {
        String v = plugin.getConfig()
                .getString("classes." + playerClass().name() + ".passives." + passiveId + "." + key, def);
        return (v != null && !v.isEmpty()) ? v : def;
    }

    @Override
    public double modifyOutgoingDamageBeforeCaps(Player attacker, LivingEntity target, double damage) {
        // «Садизм»: +3 урона при атаке со спины (КД 2 с).
        if (enabled("sadism") && isBehind(target, attacker)) {
            double bonus =
                    cfgD("sadism", "bonus", 3.0) + plugin.getSpec2Service().procBonus(attacker.getUniqueId(), "sadism");
            int cd = cfgI("sadism", "cooldown-seconds", 2);
            if (procCdOkAfterApplied(
                    attacker.getUniqueId(),
                    "sadism",
                    cd,
                    () -> plugin.getFx().procByKey(attacker, "🗡 В спину!", "sadism"))) {
                return damage + bonus;
            }
        }
        return damage;
    }

    @Override
    public void onDamageOut(EntityDamageByEntityEvent event, Player attacker, LivingEntity target, double damage) {
        // Physical and magical Path B carrier events represent one logical attack.
        if (!CombatService.claimOutgoingDamageProc(event)) {
            return;
        }
        // «Отравленные клинки»: 30% шанс → DoT NATURE poison_passive (2 с, 1 стек)
        if (enabled("poisoned_blades")) {
            double chance = cfgD("poisoned_blades", "chance", 0.30)
                    + plugin.getSpec2Service().procBonus(attacker.getUniqueId(), "poisoned_blades");
            int cd = cfgI("poisoned_blades", "cooldown-seconds", 3);
            String dotId = cfgS("poisoned_blades", "dot", "poison_passive");
            if (roll(chance) && procCdOk(attacker.getUniqueId(), "poisoned_blades", cd)) {
                plugin.getCombat().dots().applyById(attacker, target, dotId);
                plugin.getFx().procByKey(attacker, "☠ Яд!", "poisoned_blades");
            }
        }
    }
}
