package com.mystipixel.royalmayors.perk

import com.willfp.libreforge.Dispatcher
import com.willfp.libreforge.updateHolders
import org.bukkit.Bukkit
import java.lang.reflect.Method
import java.util.logging.Logger

/**
 * Reaches EcoMinions by reflection, so it stays optional: tells minion dispatchers apart and asks
 * EcoMinions to recompute every loaded minion's holders when the term changes (idle minions are not
 * re-polled on their own).
 */
object MinionHook {

    private const val API = "com.exanthiax.ecominions.api.EcoMinionsApi"
    private const val MINION = "com.exanthiax.ecominions.minions.service.Minion"
    private const val MANAGER = "com.exanthiax.ecominions.api.minion.MinionsManager"
    private const val DISPATCH = "com.exanthiax.ecominions.libreforge.MinionDispatcherKt"

    @Volatile
    private var minionClass: Class<*>? = null
    private var toDispatcher: Method? = null
    private var apiClass: Class<*>? = null
    private var logger: Logger? = null
    private var warned = false

    @JvmStatic
    fun init(log: Logger) {
        logger = log
        val plugin = Bukkit.getPluginManager().getPlugin("EcoMinions")
        if (plugin == null || !plugin.isEnabled) {
            minionClass = null
            return
        }
        try {
            val loader = plugin.javaClass.classLoader
            minionClass = Class.forName(MINION, false, loader)
            apiClass = Class.forName(API, true, loader)
            toDispatcher = Class.forName(DISPATCH, true, loader).methods.firstOrNull {
                it.name == "toDispatcher" && it.parameterCount == 1
            }
            log.info("EcoMinions found: minion perks are on.")
        } catch (e: ReflectiveOperationException) {
            minionClass = null
            log.warning("EcoMinions is installed but its classes were not found (${e.message}); minion perks are off.")
        } catch (e: LinkageError) {
            minionClass = null
            log.warning("EcoMinions is installed but its classes were not found (${e.message}); minion perks are off.")
        }
    }

    @JvmStatic
    fun isMinion(any: Any?): Boolean {
        val type = minionClass ?: return false
        return any != null && type.isInstance(any)
    }

    @JvmStatic
    fun enabled(): Boolean = minionClass != null

    /** Refreshes the holders of every loaded minion. Main thread. */
    @JvmStatic
    fun refreshAll() {
        val api = apiClass ?: return
        val convert = toDispatcher ?: return
        try {
            val instance = api.getMethod("getOrNull").invoke(null) ?: return
            val manager = api.getMethod("minions").invoke(instance) ?: return
            val managerType = Class.forName(MANAGER, true, api.classLoader)
            val all = managerType.getMethod("all").invoke(manager) as? Collection<*> ?: return
            for (minion in all) {
                if (minion == null || !isMinion(minion)) {
                    continue
                }
                val dispatcher = convert.invoke(null, minion) as? Dispatcher<*> ?: continue
                dispatcher.updateHolders()
            }
        } catch (e: Exception) {
            if (!warned) {
                warned = true
                logger?.warning("Could not refresh minion perks (${e.message}).")
            }
        }
    }
}
