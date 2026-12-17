package com.btl.ltnc.server;

import com.btl.ltnc.common.AuctionDto;
import com.btl.ltnc.common.UserDto;
import com.btl.ltnc.domain.Auction;
import com.btl.ltnc.domain.Bidder;
import com.btl.ltnc.domain.Item;
import com.btl.ltnc.domain.User;

/** Doi doi tuong domain sang DTO. */
public final class DtoMapper {
    private DtoMapper() {
    }

    public static AuctionDto toDto(Auction auction) {
        synchronized (auction) {
            Item item = auction.getItem();
            Bidder leader = auction.getHighestBidder();
            return new AuctionDto(auction.getAuctionId(), item.getCategory(), item.toSpec(), item.getItemDetails(),
                    item.calculateShippingFee(), auction.getCurrentPrice(), auction.getBidIncrement(),
                    leader == null ? null : leader.getUsername(), auction.getSeller().getUserId(),
                    auction.getSeller().getUsername(), auction.getStatus(), auction.getEndTime(),
                    auction.getRevision());
        }
    }

    public static UserDto toDto(User user) {
        return new UserDto(user.getUserId(), user.getUsername(), user.getRole(), user.isActive(),
                user.getBalance(), user.getEmail());
    }
}
