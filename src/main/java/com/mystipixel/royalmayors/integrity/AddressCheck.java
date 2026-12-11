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
 * loopback address (a proxy without forwarding), or most online players sharing one address (Geyser, a
 * shared gateway). A handful of accounts on one home address does not count as shared: that is the case
 * the cap exists for. The hash is stored even while the cap is off, so the audit still shows clusters.
 * Playtime, account age and EconGuard still apply.
 */
public final class AddressCheck {

    private final Logger logger;
    private IpHasher hasher;
    private volatile boolean crowded;
    private boolean warnedCrowded;
    private boolean warnedPrivate;

    /** The hash to store with a ballot, and whether the per-address cap is enforced for it. */
    public record Result(String hash, boolean enforce) {
        static final Result NONE = new Result(null, false);
    }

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
        int online = 0;
        for (Player player : Bukkit.getOnlinePlayers()) {
            online++;
            InetAddress address = address(player);
            if (address == null) {
                continue;
            }
            String key = Arrays.toString(IpHasher.normalise(address));
            biggest = Math.max(biggest, groups.merge(key, 1, Integer::sum));
        }
        // shared only when that one address is also most of the server (80 % or more)
        boolean now = biggest >= settings.sharedAddressThreshold && biggest * 5 >= online * 4;
        if (now && !warnedCrowded && settings.ipCheck == Settings.IpCheck.AUTO) {
            warnedCrowded = true;
            logger.warning(biggest + " online players share one address. The per-address ballot cap is off until that "
                    + "changes (behind a proxy, turn on IP forwarding). Set address-check.mode to on or off to decide yourself.");
        }
        crowded = now;
    }

    /** Main thread: the hash to store with this player's ballot, and whether the cap applies to it. */
    public Result check(Player player, long electionId, Settings settings) {
        if (settings.ipCheck == Settings.IpCheck.OFF || hasher == null) {
            return Result.NONE;
        }
        if (player.hasPermission("royalmayors.bypass.address")) {
            return Result.NONE;
        }
        InetAddress address = address(player);
        if (address == null) {
            return Result.NONE;
        }
        String hash = hasher.hash(electionId, address);
        if (settings.ipCheck == Settings.IpCheck.AUTO) {
            if (crowded) {
                return new Result(hash, false);
            }
            if (IpHasher.shared(address)) {
                if (!warnedPrivate) {
                    warnedPrivate = true;
                    logger.warning("Players connect from private or loopback addresses, so the per-address ballot cap "
                            + "is off for them. Behind a proxy, turn on IP forwarding.");
                }
                return new Result(hash, false);
            }
        }
        return new Result(hash, true);
    }

    private static InetAddress address(Player player) {
        InetSocketAddress socket = player.getAddress();
        return socket == null ? null : socket.getAddress();
    }
}
