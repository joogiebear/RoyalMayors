package com.mystipixel.royalmayors.integrity;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.InetAddress;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IntegrityTest {

    @Test
    void ipv6IsCutToSlash64AndMappedIpv4Unwrapped(@TempDir Path dir) throws Exception {
        IpHasher h = IpHasher.fromFile(dir.resolve("key.txt"));
        String a = h.hash(7, InetAddress.getByName("2001:db8:1:2:aaaa::1"));
        String b = h.hash(7, InetAddress.getByName("2001:db8:1:2:bbbb::9"));
        String c = h.hash(7, InetAddress.getByName("2001:db8:1:3::1"));
        assertEquals(a, b);
        assertNotEquals(a, c);
        assertEquals(h.hash(7, InetAddress.getByName("203.0.113.5")), h.hash(7, InetAddress.getByName("::ffff:203.0.113.5")));
    }

    @Test
    void hashesDifferPerElectionAndKey(@TempDir Path dir) throws Exception {
        IpHasher h = IpHasher.fromFile(dir.resolve("key.txt"));
        IpHasher same = IpHasher.fromFile(dir.resolve("key.txt"));
        IpHasher other = IpHasher.fromFile(dir.resolve("other.txt"));
        InetAddress ip = InetAddress.getByName("198.51.100.20");
        assertEquals(h.hash(1, ip), same.hash(1, ip));
        assertNotEquals(h.hash(1, ip), h.hash(2, ip));
        assertNotEquals(h.hash(1, ip), other.hash(1, ip));
        assertFalse(h.hash(1, ip).contains("198"));
    }

    @Test
    void sharedAddressesAreRecognised() throws Exception {
        for (String ip : new String[]{"127.0.0.1", "10.0.0.5", "192.168.1.180", "172.16.3.3", "100.64.1.1", "::1",
                "fd00::1", "fe80::1"}) {
            assertTrue(IpHasher.shared(InetAddress.getByName(ip)), ip);
        }
        assertFalse(IpHasher.shared(InetAddress.getByName("203.0.113.5")));
        assertFalse(IpHasher.shared(InetAddress.getByName("2001:db8::1")));
    }

    @Test
    void requirementsCompareNumbersAndText() {
        Requirement r = Requirement.parse("%ecoskills_total_level% >= 25");
        assertEquals("%ecoskills_total_level%", r.left());
        assertTrue(r.test("25", "25"));
        assertTrue(r.test("1,200", "25"));
        assertFalse(r.test("24", "25"));
        assertFalse(r.test("not a number", "25"));
        assertTrue(Requirement.parse("%rank% == gold").test("Gold", "gold"));
    }
}
