package com.btl.ltnc.common;

import java.io.Serializable;

/** Cac lenh client gui len. Danh tinh nguoi gui do server tu giu, khong nam trong lenh. */
public sealed interface Request extends Serializable {
    /** Goi tin kem ma de ghep voi phan hoi. */
    record Call(long id, Request request) implements Serializable {
    }

    /** Dang nhap. */
    record Login(String username, String password) implements Request {
    }

    /** Dang ky. */
    record Register(String username, String password, String email, String role, double balance)
            implements Request {
    }

    /** Lay danh sach phien. */
    record ListAuctions() implements Request {
    }

    /** Dat gia. */
    record PlaceBid(String auctionId, double amount) implements Request {
    }

    /** Bat dau gia tu dong: he thong dat gia thay nguoi mua, moi lan vua du de dan dau, khong vuot maxAmount. */
    record SetAutoBid(String auctionId, double maxAmount) implements Request {
    }

    /** Tat dau gia tu dong. Gia hien tai khong bi doi. */
    record CancelAutoBid(String auctionId) implements Request {
    }

    /** Tao phien. */
    record CreateAuction(String type, ItemSpec spec, double increment, long hours) implements Request {
    }

    /** Sua phien con OPEN. */
    record UpdateAuction(String auctionId, String type, ItemSpec spec, double increment, int expectedRevision)
            implements Request {
    }

    /** Xoa phien con OPEN; chi xoa neu phien chua bi ai sua ke tu ban expectedRevision. */
    record DeleteAuction(String auctionId, int expectedRevision) implements Request {
    }

    /** Chuyen trang thai phien; chi thuc hien neu phien dang o expectedStatus (trang thai client dang thay). */
    record ChangeStatus(String auctionId, AuctionStatus expectedStatus, AuctionStatus target) implements Request {
    }

    /** Admin lay danh sach nguoi dung. */
    record ListUsers() implements Request {
    }

    /** Admin khoa hoac mo khoa tai khoan. */
    record SetUserActive(String userId, boolean active) implements Request {
    }
}
