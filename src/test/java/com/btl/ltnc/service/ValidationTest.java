package com.btl.ltnc.service;

import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.common.Numbers;
import com.btl.ltnc.common.exception.AuthenticationException;
import com.btl.ltnc.dao.InMemoryUserDao;
import com.btl.ltnc.domain.Admin;
import com.btl.ltnc.domain.Item;
import com.btl.ltnc.factory.ItemCreators;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Du lieu sai va cac truong hop bien. */
public class ValidationTest {
    private static ItemSpec vehicle(String mileage) {
        return new ItemSpec("Xe", "", 1000, Map.of("manufacturer", "Honda", "mileage", mileage));
    }

    @Test
    void testEmailNeedsDomainSuffix() throws Exception {
        AuthService auth = new AuthService(new InMemoryUserDao());
        for (String email : new String[] {"bin@email", "bin", "@a.com", "a b@c.com", "a@.com", "a@b..com"}) {
            assertThrows(AuthenticationException.class,
                    () -> auth.register("u1", "1234", email, "SELLER", 0));
        }
        auth.register("u1", "1234", "ten.a@truong.edu.vn", "SELLER", 0);
    }

    @Test
    void testMileageUsesVietnameseGrouping() {
        Item item = ItemCreators.create("VEHICLE", "I1", vehicle("12.000"));
        assertEquals("12000", item.attributes().get("mileage"));
        for (String bad : new String[] {"12.5", "-1", "abc", "1.000,000"}) {
            assertThrows(IllegalArgumentException.class,
                    () -> ItemCreators.create("VEHICLE", "I2", vehicle(bad)));
        }
    }

    @Test
    void testNumbers() {
        assertEquals(30_500_000, Numbers.parseWhole("30.500.000"));
        assertEquals(30_500_000, Numbers.parseWhole(" 30,500,000 "));
        assertThrows(NumberFormatException.class, () -> Numbers.parseWhole("1.5"));
        assertThrows(NumberFormatException.class, () -> Numbers.parseWhole(""));
    }

    @Test
    void testAdminCannotLockOwnAccount() throws Exception {
        InMemoryUserDao dao = new InMemoryUserDao();
        Admin admin = new Admin("U1", "admin", "1234", "a@b.com");
        dao.save(admin);
        AuthenticationException error = assertThrows(AuthenticationException.class,
                () -> new UserService(dao).setActive(admin, "U1", false));
        assertEquals("Không thể khóa chính tài khoản đang đăng nhập", error.getMessage());
        assertTrue(admin.isActive());
    }
}
