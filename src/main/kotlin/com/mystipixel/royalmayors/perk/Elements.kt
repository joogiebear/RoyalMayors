package com.mystipixel.royalmayors.perk

import com.mystipixel.royalmayors.election.Office
import com.willfp.eco.core.config.interfaces.Config
import com.willfp.libreforge.Dispatcher
import com.willfp.libreforge.NoCompileData
import com.willfp.libreforge.ProvidedHolder
import com.willfp.libreforge.arguments
import com.willfp.libreforge.conditions.Condition
import com.willfp.libreforge.conditions.Conditions
import com.willfp.libreforge.effects.Effects
import com.willfp.libreforge.toDispatcher
import com.willfp.libreforge.triggers.Trigger
import com.willfp.libreforge.triggers.TriggerData
import com.willfp.libreforge.triggers.TriggerParameter
import com.willfp.libreforge.triggers.Triggers
import org.bukkit.entity.Player

/**
 * RoyalMayors' libreforge elements, usable in any eco plugin's configs:
 * - effect `royal_modifier`
 * - conditions `mayor_is`, `perk_active`, `election_open`
 * - trigger `cast_ballot` (fires once per player per election; `text` is the candidate id)
 */
object Elements {

    @JvmStatic
    fun register() {
        Effects.register(ModifierEffect)
        Conditions.register(MayorIs)
        Conditions.register(PerkActive)
        Conditions.register(ElectionOpen)
        Triggers.register(CastBallot)
    }

    object MayorIs : Condition<NoCompileData>("mayor_is") {
        override val description = "Passes when the given candidate is mayor (or minister, with minister: true)."
        override val categories = setOf("royalmayors")
        override val arguments = arguments {
            require("candidate", "You must specify the candidate!")
        }

        override fun isMet(dispatcher: Dispatcher<*>, config: Config, holder: ProvidedHolder, compileData: NoCompileData): Boolean {
            val office = Office.current()
            val wanted = config.getString("candidate").lowercase()
            return if (config.getBool("minister")) office.minister == wanted else office.mayor == wanted
        }
    }

    object PerkActive : Condition<NoCompileData>("perk_active") {
        override val description = "Passes while the given mayor perk is active."
        override val categories = setOf("royalmayors")
        override val arguments = arguments {
            require("perk", "You must specify the perk!")
        }

        override fun isMet(dispatcher: Dispatcher<*>, config: Config, holder: ProvidedHolder, compileData: NoCompileData): Boolean {
            return Office.current().allPerks().contains(config.getString("perk").lowercase())
        }
    }

    object ElectionOpen : Condition<NoCompileData>("election_open") {
        override val description = "Passes while an election is open."
        override val categories = setOf("royalmayors")

        override fun isMet(dispatcher: Dispatcher<*>, config: Config, holder: ProvidedHolder, compileData: NoCompileData): Boolean {
            return Office.electionOpen()
        }
    }

    object CastBallot : Trigger("cast_ballot") {
        override val description = "Fires once per election when a player casts their first ballot."
        override val categories = setOf("royalmayors")
        override val parameters = setOf(TriggerParameter.PLAYER, TriggerParameter.LOCATION, TriggerParameter.TEXT)

        @JvmStatic
        fun fire(player: Player, candidate: String) {
            dispatch(player.toDispatcher(), TriggerData(player = player, location = player.location, text = candidate),
                null, false)
        }
    }
}
