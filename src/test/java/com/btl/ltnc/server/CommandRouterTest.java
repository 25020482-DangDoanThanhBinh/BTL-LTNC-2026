package com.btl.ltnc.server;

import com.btl.ltnc.common.Request;
import com.btl.ltnc.dao.InMemoryAuctionDao;
import com.btl.ltnc.dao.InMemoryUserDao;
import com.btl.ltnc.domain.User;
import com.btl.ltnc.service.AuctionService;
import com.btl.ltnc.service.AuthService;
import com.btl.ltnc.service.UserService;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Chi lenh thay doi du lieu moi danh dau can luu. */
public class CommandRouterTest {
    @Test
    void testOnlyWritesMarkDataDirty() {
        InMemoryUserDao users = new InMemoryUserDao();
        AtomicInteger saves = new AtomicInteger();
        CommandRouter router = new CommandRouter(new AuctionService(new InMemoryAuctionDao()),
                new AuthService(users), new UserService(users), saves::incrementAndGet);
        ClientContext client = new ClientContext() {
            private User current;

            @Override
            public void login(User user) {
                current = user;
            }

            @Override
            public User user() {
                return current;
            }
        };
        router.route(new Request.Call(1, new Request.Register("a", "1234", "a@b.com", "SELLER", 0)), client);
        assertEquals(1, saves.get());
        router.route(new Request.Call(2, new Request.Login("a", "1234")), client);
        router.route(new Request.Call(3, new Request.ListAuctions()), client);
        assertEquals(1, saves.get());
    }
}
