package com.mystipixel.royalmayors.perk

import com.mystipixel.royalmayors.modifier.ModifierRegistry
import com.willfp.eco.core.config.interfaces.Config
import com.willfp.libreforge.Dispatcher
import com.willfp.libreforge.NoCompileData
import com.willfp.libreforge.ProvidedHolder
import com.willfp.libreforge.arguments
import com.willfp.libreforge.effects.Effect
import com.willfp.libreforge.effects.Identifiers
import org.bukkit.entity.Player

/**
 * `royal_modifier`: a named multiplier other plugins read through RoyalModifiers (auction fee, Bazaar
 * spread, bank interest...). Permanent, so it holds while the holder applies to the player.
 *
 * ```yaml
 * - id: royal_modifier
 *   args:
 *     key: auction_fee
 *     multiplier: 0.5
 * ```
 */
object ModifierEffect : Effect<NoCompileData>("royal_modifier") {

    override val description = "Sets a named multiplier that other plugins read (fees, spreads, interest)."
    override val categories = setOf("royalmayors")
    override val isPermanent = true

    override val arguments = arguments {
        require("key", "You must specify the modifier key!")
        require("multiplier", "You must specify the multiplier!")
    }

    override fun onEnable(
        dispatcher: Dispatcher<*>,
        config: Config,
        identifiers: Identifiers,
        holder: ProvidedHolder,
        compileData: NoCompileData
    ) {
        val player = dispatcher.dispatcher as? Player ?: return
        val key = config.getString("key")
        val multiplier = config.getDoubleFromExpression("multiplier", player)
        ModifierRegistry.put(player.uniqueId, identifiers.uuid, key, multiplier)
    }

    override fun onDisable(dispatcher: Dispatcher<*>, identifiers: Identifiers, holder: ProvidedHolder) {
        val player = dispatcher.dispatcher as? Player ?: return
        ModifierRegistry.remove(player.uniqueId, identifiers.uuid)
    }
}
