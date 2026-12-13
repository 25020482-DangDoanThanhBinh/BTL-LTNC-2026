package com.btl.ltnc.domain;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Mat khau khong duoc luu dang chu thuong. */
public class PasswordTest {
    private static byte[] serialize(User user) throws Exception {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(buffer)) {
            out.writeObject(user);
        }
        return buffer.toByteArray();
    }

    private static boolean contains(byte[] data, String text) {
        return new String(data, StandardCharsets.ISO_8859_1).contains(text);
    }

    @Test
    void testStoredDataHasNoPlainPassword() throws Exception {
        User user = new Seller("U1", "a", "bi-mat-123", "a@b.com");
        assertTrue(user.passwordMatches("bi-mat-123"));
        assertFalse(user.passwordMatches("sai"));
        assertFalse(user.passwordMatches(null));
        assertFalse(contains(serialize(user), "bi-mat-123"));
    }

    @Test
    void testOldPlainDataIsUpgradedOnLoad() throws Exception {
        User user = new Seller("U1", "a", "x", "a@b.com");
        Field field = User.class.getDeclaredField("password");
        field.setAccessible(true);
        field.set(user, "mat-khau-cu");
        byte[] old = serialize(user);
        User loaded = (User) new ObjectInputStream(new ByteArrayInputStream(old)).readObject();
        assertTrue(loaded.passwordMatches("mat-khau-cu"));
        assertFalse(contains(serialize(loaded), "mat-khau-cu"));
    }
}
