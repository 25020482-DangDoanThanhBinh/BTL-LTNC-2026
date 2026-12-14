package com.btl.ltnc.dao;

import com.btl.ltnc.domain.Seller;
import com.btl.ltnc.domain.User;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Luu va tim nguoi dung trong bo nho. */
public class InMemoryUserDaoTest {
    private final UserDao dao = new InMemoryUserDao();

    private User seller(String id, String name) {
        return new Seller(id, name, "1234", name + "@gmail.com");
    }

    @Test
    void testFindByIdAndUsernameIgnoringCase() {
        User user = seller("U01", "NguoiBan");
        dao.save(user);
        assertSame(user, dao.findById("U01"));
        assertSame(user, dao.findByUsername("nguoiban"));
        assertNull(dao.findById("U99"));
        assertNull(dao.findByUsername("khongco"));
    }

    @Test
    void testSameIdReplaces() {
        dao.save(seller("U01", "cu"));
        dao.save(seller("U01", "moi"));
        assertEquals(1, dao.findAll().size());
        assertNull(dao.findByUsername("cu"));
        assertNotNull(dao.findByUsername("moi"));
    }

    @Test
    void testFindAllReturnsCopy() {
        dao.save(seller("U01", "a"));
        dao.findAll().clear();
        assertEquals(1, dao.findAll().size());
    }
}
