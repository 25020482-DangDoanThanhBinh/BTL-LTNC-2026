package com.btl.ltnc.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.btl.ltnc.common.exception.AuthenticationException;
import com.btl.ltnc.dao.InMemoryUserDao;
import com.btl.ltnc.domain.Bidder;
import com.btl.ltnc.domain.User;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Kiem thu dang ky va dang nhap trong AuthService.
 *
 * <p>Moi du lieu dau vao sai deu phai thanh AuthenticationException kem cau bao loi ro rang, khong
 * bao gio lot thanh NullPointerException hay IllegalArgumentException len toi client.
 */
class AuthRegistrationTest {
    private InMemoryUserDao dao;
    private AuthService auth;

    @BeforeEach
    void setUp() {
        dao = new InMemoryUserDao();
        auth = new AuthService(dao);
    }

    /** Moi dong: ten, mat khau, email, vai tro, so du, mot doan cua cau bao loi mong doi. */
    @ParameterizedTest(name = "{5}")
    @CsvSource(nullValues = "NULL", value = {
        "NULL,  1234, a@gmail.com, BIDDER,   0,    Tên đăng nhập",
        "'   ', 1234, a@gmail.com, BIDDER,   0,    Tên đăng nhập",
        "an,    NULL, a@gmail.com, BIDDER,   0,    Mật khẩu",
        "an,    123,  a@gmail.com, BIDDER,   0,    Mật khẩu",
        "an,    1234, NULL,        BIDDER,   0,    Email",
        "an,    1234, a@gmail,     BIDDER,   0,    Email",
        "an,    1234, a@gmail.com, ADMIN,    0,    Vai trò",
        "an,    1234, a@gmail.com, NULL,     0,    Vai trò",
        "an,    1234, a@gmail.com, BIDDER,   -1,   số dư",
        "an,    1234, a@gmail.com, BIDDER,   NaN,  số dư",
    })
    void testInvalidRegistrationIsRejectedWithMessage(String username, String password, String email,
            String role, double balance, String expectedMessage) {
        AuthenticationException e = assertThrows(AuthenticationException.class,
                () -> auth.register(username, password, email, role, balance));
        assertTrue(e.getMessage().contains(expectedMessage), e.getMessage());
        assertTrue(dao.findAll().isEmpty(), "dang ky loi khong duoc luu nguoi dung");
    }

    @Test
    void testRegisterTrimsInputAndAcceptsLowercaseRole() throws Exception {
        User user = auth.register("  binh  ", "1234", "  b@gmail.com ", "bidder", 500);
        assertEquals("binh", user.getUsername());
        assertEquals("b@gmail.com", user.getEmail());
        assertEquals("BIDDER", user.getRole());
        assertEquals(500, user.getBalance());
        assertEquals("binh", auth.login(" binh ", "1234").getUsername());
    }

    @Test
    void testDuplicateUsernameIsCheckedAfterTrim() throws Exception {
        auth.register("binh", "1234", "b@gmail.com", "SELLER", 0);
        AuthenticationException e = assertThrows(AuthenticationException.class,
                () -> auth.register(" binh ", "5678", "c@gmail.com", "SELLER", 0));
        assertTrue(e.getMessage().contains("đã tồn tại"));
    }

    @Test
    void testIdsAreUniqueAndSkipExistingOnes() throws Exception {
        dao.save(new Bidder("U101", "cu", "1234", "cu@gmail.com", 0));
        User first = auth.register("moi1", "1234", "m1@gmail.com", "SELLER", 0);
        User second = auth.register("moi2", "1234", "m2@gmail.com", "SELLER", 0);
        assertNotEquals("U101", first.getUserId(), "khong duoc ghi de id da co");
        assertNotEquals(first.getUserId(), second.getUserId());
    }

    @Test
    void testPasswordIsNotStoredInPlainText() throws Exception {
        User user = auth.register("binh", "matkhau", "b@gmail.com", "SELLER", 0);
        assertTrue(user.passwordMatches("matkhau"));
        assertFalse(user.passwordMatches("MATKHAU"));
        assertFalse(user.passwordMatches(null));
    }

    @Test
    void testLoginWithNullUsernameIsAuthenticationError() {
        assertThrows(AuthenticationException.class, () -> auth.login(null, "1234"));
    }

    /** 20 luong cung dang ky mot ten: register la synchronized nen chi dung 1 luong thanh cong. */
    @Test
    @Timeout(value = 20, unit = TimeUnit.SECONDS)
    void testConcurrentRegistrationOfSameNameHasOneWinner() throws Exception {
        int threads = 20;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(threads);
        AtomicInteger ok = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();
        for (int i = 0; i < threads; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                    auth.register("trung", "1234", "t@gmail.com", "SELLER", 0);
                    ok.incrementAndGet();
                } catch (AuthenticationException e) {
                    rejected.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        assertTrue(done.await(15, TimeUnit.SECONDS));
        pool.shutdownNow();
        assertEquals(1, ok.get());
        assertEquals(threads - 1, rejected.get());
        assertEquals(1, dao.findAll().size());
    }
}
