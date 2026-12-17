package com.btl.ltnc.client;

import com.btl.ltnc.common.AuctionDto;
import com.btl.ltnc.common.AuctionStatus;
import com.btl.ltnc.common.Event;
import com.btl.ltnc.common.ItemSpec;
import com.btl.ltnc.common.Request;
import com.btl.ltnc.common.UserDto;
import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;

/** Gateway qua socket. */
public class RemoteGateway implements AuctionGateway {
    private final AuctionClient client;

    public RemoteGateway(String host, int port) throws IOException {
        client = new AuctionClient(host, port);
    }

    @Override
    public UserDto login(String username, String password) throws IOException {
        return (UserDto) client.send(new Request.Login(username, password));
    }

    @Override
    public UserDto register(String username, String password, String email, String role, double balance)
            throws IOException {
        return (UserDto) client.send(new Request.Register(username, password, email, role, balance));
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<AuctionDto> listAuctions() throws IOException {
        return (List<AuctionDto>) client.send(new Request.ListAuctions());
    }

    @Override
    public void placeBid(String auctionId, double amount) throws IOException {
        client.send(new Request.PlaceBid(auctionId, amount));
    }

    @Override
    public void setAutoBid(String auctionId, double maxAmount) throws IOException {
        client.send(new Request.SetAutoBid(auctionId, maxAmount));
    }

    @Override
    public void cancelAutoBid(String auctionId) throws IOException {
        client.send(new Request.CancelAutoBid(auctionId));
    }

    @Override
    public String createAuction(String type, ItemSpec spec, double increment, long hours) throws IOException {
        return (String) client.send(new Request.CreateAuction(type, spec, increment, hours));
    }

    @Override
    public void updateAuction(String auctionId, String type, ItemSpec spec, double increment, int expectedRevision)
            throws IOException {
        client.send(new Request.UpdateAuction(auctionId, type, spec, increment,
                expectedRevision));
    }

    @Override
    public void deleteAuction(String auctionId, int expectedRevision) throws IOException {
        client.send(new Request.DeleteAuction(auctionId, expectedRevision));
    }

    @Override
    public void changeStatus(String auctionId, AuctionStatus expected, AuctionStatus target) throws IOException {
        client.send(new Request.ChangeStatus(auctionId, expected, target));
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<UserDto> listUsers() throws IOException {
        return (List<UserDto>) client.send(new Request.ListUsers());
    }

    @Override
    public void setUserActive(String userId, boolean active) throws IOException {
        client.send(new Request.SetUserActive(userId, active));
    }

    @Override
    public void onEvent(Consumer<Event> listener) {
        client.onEvent(listener);
    }

    @Override
    public void onDisconnect(Runnable action) {
        client.onDisconnect(action);
    }

    @Override
    public boolean isConnected() {
        return client.isConnected();
    }

    @Override
    public void close() {
        client.close();
    }
}
