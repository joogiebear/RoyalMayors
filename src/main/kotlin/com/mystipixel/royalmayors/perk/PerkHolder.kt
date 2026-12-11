package com.mystipixel.royalmayors.perk

import com.willfp.eco.core.EcoPlugin
import com.willfp.eco.core.config.TransientConfig
import com.willfp.eco.core.config.interfaces.Config
import com.willfp.libreforge.Holder
import com.willfp.libreforge.ViolationContext
import com.willfp.libreforge.conditions.ConditionList
import com.willfp.libreforge.conditions.Conditions
import com.willfp.libreforge.effects.EffectList
import com.willfp.libreforge.effects.Effects
import org.bukkit.NamespacedKey
import org.bukkit.configuration.ConfigurationSection

/** One compiled effect block of a perk: its player effects, its minister version, or its minion effects. */
class PerkHolder(
    override val id: NamespacedKey,
    override val effects: EffectList,
    override val conditions: ConditionList
) : Holder

/** Compiles `<effectsPath>` and `conditions` of a perk file, or null when the block is empty. */
fun compilePerkHolder(
    plugin: EcoPlugin,
    id: NamespacedKey,
    section: ConfigurationSection,
    effectsPath: String,
    context: ViolationContext,
    refused: Set<String> = emptySet(),
    incomplete: () -> Unit = {}
): PerkHolder? {
    val effects = section.toConfigList(effectsPath).filter { cfg ->
        val effectId = cfg.getString("id")
        if (effectId in refused) {
            plugin.logger.warning("${context}: effect '$effectId' cannot be used here and was left out.")
            false
        } else {
            true
        }
    }
    if (effects.isEmpty()) {
        return null
    }
    val conditions = section.toConfigList("conditions")
    // an id libreforge doesn't know is logged and left out by the compile below; catch it here too, since
    // some versions keep an empty block for it and the counts alone don't show it
    if (effects.any { Effects.get(it.getString("id")) == null }
        || conditions.any { Conditions.get(it.getString("id")) == null }) {
        incomplete()
    }
    val holder = PerkHolder(
        id,
        Effects.compile(effects, context.with(effectsPath)),
        Conditions.compile(conditions, context.with("conditions"))
    )
    // libreforge logs a bad effect or condition and leaves it out; the caller decides what that means
    if (holder.effects.size < effects.size || holder.conditions.size < conditions.size) {
        incomplete()
    }
    return if (holder.effects.isEmpty()) null else holder
}

internal fun ConfigurationSection.toConfigList(path: String): List<Config> =
    getMapList(path).map { raw ->
        @Suppress("UNCHECKED_CAST")
        TransientConfig(raw.entries.associate { (k, v) -> k.toString() to v } as Map<String, Any>)
    }
