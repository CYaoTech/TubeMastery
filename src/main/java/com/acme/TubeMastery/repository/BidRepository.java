package com.acme.TubeMastery.repository;

import com.acme.TubeMastery.model.Bid;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BidRepository extends JpaRepository<Bid, Long> {

    boolean existsByBidder_IdUser(Long userId);

    List<Bid> findByAuctionIdOrderByAmountDesc(Long auctionId);
}
