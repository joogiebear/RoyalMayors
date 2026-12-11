package com.mystipixel.royalmayors.integrity;

import com.mystipixel.royalmayors.config.Settings;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

/**
 * Decides whether the per-address ballot cap applies, and hashes the address when it does.
 *
 * <p>In {@code auto} mode the cap turns itself off when addresses cannot tell players apart: a private or
 * loopback address (a proxy without forwarding), or many online players sharing one address (Geyser, a
 * shared gateway). Playtime, account age and EconGuard still apply then.
 */
public final class AddressCheck {

    private final Logger logger;
    private IpHasher hasher;
    private volatile boolean crowded;
    private boolean warnedCrowded;
    private boolean warnedPrivate;

    public AddressCheck(Logger logger) {
        this.logger = logger;
    }

    public void setHasher(IpHasher hasher) {
        this.hasher = hasher;
    }

    /** Main thread, every few seconds: notice when too many online players share one address. */
    public void survey(Settings settings) {
        Map<String, Integer> groups = new HashMap<>();
        int biggest = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            InetAddress address = address(player);
            if (address == null) {
                continue;
            }
            String key = Arrays.toString(IpHasher.normalise(address));
            biggest = Math.max(biggest, groups.merge(key, 1, Integer::sum));
        }
        boolean now = biggest >= settings.sharedAddressThreshold;
        if (now && !warnedCrowded && settings.ipCheck == Settings.IpCheck.AUTO) {
            warnedCrowded = true;
            logger.warning(biggest + " online players share one address. The per-address ballot cap is off until that "
                    + "changes (behind a proxy, turn on IP forwarding). Set address-check.mode to on or off to decide yourself.");
        }
        crowded = now;
    }

    /** The hash to store with this player's ballot, or null when the cap does not apply. */
    public String hashFor(Player player, long electionId, Settings settings) {
        if (settings.ipCheck == Settings.IpCheck.OFF || hasher == null) {
            return null;
        }
        if (player.hasPermission("royalmayors.bypass.address")) {
            return null;
        }
        InetAddress address = address(player);
        if (address == null) {
            return null;
        }
        if (settings.ipCheck == Settings.IpCheck.AUTO) {
            if (crowded) {
                return null;
            }
            if (IpHasher.shared(address)) {
                if (!warnedPrivate) {
                    warnedPrivate = true;
                    logger.warning("Players connect from private or loopback addresses, so the per-address ballot cap "
                            + "is off for them. Behind a proxy, turn on IP forwarding.");
                }
                return null;
            }
        }
        return hasher.hash(electionId, address);
    }

    private static InetAddress address(Player player) {
        InetSocketAddress socket = player.getAddress();
        return socket == null ? null : socket.getAddress();
    }
}
