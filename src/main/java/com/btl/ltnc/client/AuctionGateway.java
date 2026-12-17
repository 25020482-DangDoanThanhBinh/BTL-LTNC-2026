package com.btl.ltnc.client;

import com.btl.ltnc.common.AuctionDto;
import com.btl.ltnc.common.AuctionStatus;
import com.btl.ltnc.common.Event;
import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.common.UserDto;
import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;

/** Duong di duy nhat tu GUI toi he thong. */
public interface AuctionGateway extends AutoCloseable {
    UserDto login(String username, String password) throws IOException;

    UserDto register(String username, String password, String email, String role, double balance)
            throws IOException;

    List<AuctionDto> listAuctions() throws IOException;

    void placeBid(String auctionId, double amount) throws IOException;

    void setAutoBid(String auctionId, double maxAmount) throws IOException;

    void cancelAutoBid(String auctionId) throws IOException;

    String createAuction(String type, ItemSpec spec, double increment, long hours) throws IOException;

    void updateAuction(String auctionId, String type, ItemSpec spec, double increment, int expectedRevision)
            throws IOException;

    void deleteAuction(String auctionId, int expectedRevision) throws IOException;

    void changeStatus(String auctionId, AuctionStatus expected, AuctionStatus target) throws IOException;

    List<UserDto> listUsers() throws IOException;

    void setUserActive(String userId, boolean active) throws IOException;

    void onEvent(Consumer<Event> listener);

    void onDisconnect(Runnable action);

    boolean isConnected();

    @Override
    void close();
}
