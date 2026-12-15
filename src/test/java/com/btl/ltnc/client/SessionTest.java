package com.btl.ltnc.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.btl.ltnc.common.UserDto;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Kiem thu Singleton Session phia client.
 *
 * <p>Session dung eager initialization (static final INSTANCE) nen JVM dam bao chi tao mot lan,
 * ke ca khi nhieu luong goi getInstance cung luc.
 */
class SessionTest {

    @AfterEach
    void tearDown() {
        Session.getInstance().logout();
    }

    @Test
    void testGetInstanceAlwaysReturnsSameObject() {
        assertSame(Session.getInstance(), Session.getInstance());
    }

    @Test
    void testSameInstanceAcrossThreads() throws Exception {
        Set<Session> seen = ConcurrentHashMap.newKeySet();
        ExecutorService pool = Executors.newFixedThreadPool(8);
        for (int i = 0; i < 50; i++) {
            pool.submit(() -> seen.add(Session.getInstance()));
        }
        pool.shutdown();
        pool.awaitTermination(5, TimeUnit.SECONDS);
        assertEquals(1, seen.size());
    }

    @Test
    void testSetUserThenLogoutClearsState() {
        Session session = Session.getInstance();
        UserDto user = new UserDto("U1", "nguoimua1", "BIDDER", true, 1000, "a@gmail.com");
        session.setUser(user);
        assertSame(user, session.user());
        session.logout();
        assertNull(session.user());
        assertNull(session.gateway());
    }

    @Test
    void testLogoutWithoutLoginIsSafe() {
        Session.getInstance().logout();
        Session.getInstance().logout();
        assertNull(Session.getInstance().user());
    }
}
