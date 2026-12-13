package com.btl.ltnc.server.command;

import com.btl.ltnc.common.exception.AuthenticationException;
import com.btl.ltnc.domain.Admin;
import com.btl.ltnc.domain.Auction;
import com.btl.ltnc.domain.User;

/** Chi chu phien hoac Admin duoc quan ly phien. */
final class Permissions {
    private Permissions() {
    }

    static void requireManager(User user, Auction auction) throws AuthenticationException {
        if (!(user instanceof Admin) && !user.getUserId().equals(auction.getSeller().getUserId())) {
            throw new AuthenticationException("Bạn không có quyền quản lý phiên này");
        }
    }
}
