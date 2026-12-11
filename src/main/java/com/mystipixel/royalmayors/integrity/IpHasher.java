package com.mystipixel.royalmayors.integrity;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Turns an address into a keyed hash for the per-address ballot cap. Raw addresses are never stored.
 *
 * <ul>
 *   <li>HMAC-SHA-256 with a secret key kept in a file outside the database. Every server of a network needs
 *       the same key file, or the cap only works per server.</li>
 *   <li>The election id is mixed in, so hashes from two elections cannot be linked to each other.</li>
 *   <li>IPv6 is cut to its /64 first: one household or host usually gets a whole /64.</li>
 * </ul>
 */
public final class IpHasher {

    private final byte[] key;

    public IpHasher(byte[] key) {
        if (key.length < 16) {
            throw new IllegalArgumentException("key too short");
        }
        this.key = key.clone();
    }

    /** Reads the key file, creating it with 32 random bytes the first time. */
    public static IpHasher fromFile(Path file) throws IOException {
        if (!Files.exists(file)) {
            byte[] fresh = new byte[32];
            new SecureRandom().nextBytes(fresh);
            Files.createDirectories(file.toAbsolutePath().getParent());
            createPrivate(file);
            Files.writeString(file, Base64.getEncoder().encodeToString(fresh) + "\n", StandardCharsets.UTF_8);
        }
        String text = Files.readString(file, StandardCharsets.UTF_8).trim();
        return new IpHasher(Base64.getDecoder().decode(text));
    }

    // owner-only from the moment it exists, so the key is never readable under a loose umask
    private static void createPrivate(Path file) throws IOException {
        try {
            Files.createFile(file, java.nio.file.attribute.PosixFilePermissions.asFileAttribute(
                    java.nio.file.attribute.PosixFilePermissions.fromString("rw-------")));
        } catch (UnsupportedOperationException e) {
            // not a POSIX file system (Windows); the data folder's own permissions apply
            Files.createFile(file);
        }
    }

    public String hash(long electionId, InetAddress address) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            mac.update(Long.toString(electionId).getBytes(StandardCharsets.UTF_8));
            mac.update((byte) '|');
            mac.update(normalise(address));
            return HexFormat.of().formatHex(mac.doFinal()).substring(0, 32);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 unavailable", e);
        }
    }

    /** The bytes that identify an address for the cap: IPv4 as is, IPv6 cut to /64, mapped IPv4 unwrapped. */
    static byte[] normalise(InetAddress address) {
        byte[] raw = address.getAddress();
        if (address instanceof Inet6Address) {
            // ::ffff:a.b.c.d is really IPv4
            boolean mapped = true;
            for (int i = 0; i < 10; i++) {
                mapped &= raw[i] == 0;
            }
            mapped &= raw[10] == (byte) 0xff && raw[11] == (byte) 0xff;
            if (mapped) {
                return new byte[]{raw[12], raw[13], raw[14], raw[15]};
            }
            byte[] prefix = new byte[8];
            System.arraycopy(raw, 0, prefix, 0, 8);
            return prefix;
        }
        return raw;
    }

    /**
     * True for addresses that cannot tell players apart: loopback, private ranges, link-local, carrier-grade
     * NAT and unspecified. A player on one of these is almost always behind a proxy (Velocity, BungeeCord,
     * Geyser) without address forwarding, where every player shares it.
     */
    public static boolean shared(InetAddress address) {
        if (address == null) {
            return true;
        }
        if (address.isLoopbackAddress() || address.isAnyLocalAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()) {
            return true;
        }
        byte[] raw = address.getAddress();
        if (address instanceof Inet4Address) {
            int a = raw[0] & 0xff;
            int b = raw[1] & 0xff;
            return a == 100 && b >= 64 && b <= 127; // 100.64.0.0/10
        }
        // fc00::/7 unique local
        return (raw[0] & 0xfe) == 0xfc;
    }
}
