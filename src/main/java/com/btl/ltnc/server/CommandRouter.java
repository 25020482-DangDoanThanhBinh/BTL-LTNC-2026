package com.btl.ltnc.server;

import com.btl.ltnc.common.Request;
import com.btl.ltnc.common.Response;
import com.btl.ltnc.common.exception.AuctionClosedException;
import com.btl.ltnc.common.exception.AuthenticationException;
import com.btl.ltnc.common.exception.InvalidBidException;
import com.btl.ltnc.common.exception.StaleDataException;
import com.btl.ltnc.server.command.BidCommand;
import com.btl.ltnc.server.command.CancelAutoBidCommand;
import com.btl.ltnc.server.command.ChangeStatusCommand;
import com.btl.ltnc.server.command.Command;
import com.btl.ltnc.server.command.CreateAuctionCommand;
import com.btl.ltnc.server.command.DeleteAuctionCommand;
import com.btl.ltnc.server.command.ListAuctionsCommand;
import com.btl.ltnc.server.command.ListUsersCommand;
import com.btl.ltnc.server.command.LoginCommand;
import com.btl.ltnc.server.command.RegisterCommand;
import com.btl.ltnc.server.command.SetAutoBidCommand;
import com.btl.ltnc.server.command.SetUserActiveCommand;
import com.btl.ltnc.server.command.UpdateAuctionCommand;
import com.btl.ltnc.service.AuctionService;
import com.btl.ltnc.service.AuthService;
import com.btl.ltnc.service.UserService;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Chuyen moi lenh toi Command tuong ung. */
public class CommandRouter {
    /** Lenh chi doc: xong khong can ghi lai file. */
    private static final Set<Class<? extends Request>> READ_ONLY =
            Set.of(Request.Login.class, Request.ListAuctions.class, Request.ListUsers.class);

    private final Map<Class<? extends Request>, Command<?>> commands = new HashMap<>();
    private final Runnable afterSuccess;

    public CommandRouter(AuctionService auctions, AuthService auth, UserService users, Runnable afterSuccess) {
        this.afterSuccess = afterSuccess;
        register(Request.Login.class, new LoginCommand(auth));
        register(Request.Register.class, new RegisterCommand(auth));
        register(Request.ListAuctions.class, new ListAuctionsCommand(auctions));
        register(Request.PlaceBid.class, new BidCommand(auctions));
        register(Request.SetAutoBid.class, new SetAutoBidCommand(auctions));
        register(Request.CancelAutoBid.class, new CancelAutoBidCommand(auctions));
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
            if (!READ_ONLY.contains(call.request().getClass())) {
                afterSuccess.run();
            }
            return response;
        } catch (InvalidBidException | AuctionClosedException | AuthenticationException
                | StaleDataException ex) {
            return failure(call, ex.getMessage());
        } catch (NumberFormatException ex) {
            return failure(call, "Giá trị số không hợp lệ");
        } catch (IllegalArgumentException ex) {
            return failure(call, ex.getMessage());
        } catch (Exception ex) {
            System.err.println("[Server] Lỗi không mong muốn: " + ex);
            return failure(call, "Đã xảy ra lỗi ở máy chủ. Vui lòng thử lại.");
        }
    }

    private static Response failure(Request.Call call, String message) {
        return new Response(call.id(), message, null);
    }
}
