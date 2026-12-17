package com.btl.ltnc.storage;

import com.btl.ltnc.domain.Auction;
import com.btl.ltnc.domain.User;
import java.io.Serializable;
import java.util.List;

/** Du lieu luu xuong file. */
public record Snapshot(List<User> users, List<Auction> auctions) implements Serializable {
}
