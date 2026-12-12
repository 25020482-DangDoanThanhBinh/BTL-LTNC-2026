package com.btl.ltnc.server;

import com.btl.ltnc.common.Request;
import com.btl.ltnc.common.Response;
import com.btl.ltnc.server.command.BidCommand;
import com.btl.ltnc.server.command.ChangeStatusCommand;
import com.btl.ltnc.server.command.Command;
import com.btl.ltnc.server.command.CreateAuctionCommand;
import com.btl.ltnc.server.command.DeleteAuctionCommand;
import com.btl.ltnc.server.command.ListAuctionsCommand;
import com.btl.ltnc.server.command.ListUsersCommand;
import com.btl.ltnc.server.command.LoginCommand;
import com.btl.ltnc.server.command.RegisterCommand;
import com.btl.ltnc.server.command.SetUserActiveCommand;
import com.btl.ltnc.server.command.UpdateAuctionCommand;
import com.btl.ltnc.service.AuctionService;
import com.btl.ltnc.service.AuthService;
import com.btl.ltnc.service.UserService;
import java.util.HashMap;
import java.util.Map;

/** Chuyen moi lenh toi Command tuong ung. */
public class CommandRouter {
    private final Map<Class<? extends Request>, Command<?>> commands = new HashMap<>();
    private final Runnable afterSuccess;

    public CommandRouter(AuctionService auctions, AuthService auth, UserService users, Runnable afterSuccess) {
        this.afterSuccess = afterSuccess;
        register(Request.Login.class, new LoginCommand(auth));
        register(Request.Register.class, new RegisterCommand(auth));
        register(Request.ListAuctions.class, new ListAuctionsCommand(auctions));
        register(Request.PlaceBid.class, new BidCommand(auctions));
        register(Request.CreateAuction.class, new CreateAuctionCommand(auctions));
        register(Request.UpdateAuction.class, new UpdateAuctionCommand(auctions));
        register(Request.DeleteAuction.class, new DeleteAuctionCommand(auctions));
        register(Request.ChangeStatus.class, new ChangeStatusCommand(auctions));
        register(Request.ListUsers.class, new ListUsersCommand(users));
        register(Request.SetUserActive.class, new SetUserActiveCommand(users));
    }

    private <R extends Request> void register(Class<R> type, Command<R> command) {
        commands.put(type, command);
    }

    @SuppressWarnings("unchecked")
    public Response route(Request.Call call, ClientContext client) {
        try {
            Command<Request> command = (Command<Request>) commands.get(call.request().getClass());
            Response response = new Response(call.id(), null, command.execute(call.request(), client));
            afterSuccess.run();
            return response;
        } catch (Exception ex) {
            String message = ex.getMessage() == null ? "Yeu cau khong hop le" : ex.getMessage();
            return new Response(call.id(), message, null);
        }
    }
}
