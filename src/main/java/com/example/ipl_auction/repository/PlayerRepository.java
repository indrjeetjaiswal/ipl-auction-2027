package com.example.ipl_auction.repository;

import com.example.ipl_auction.entity.Player;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface PlayerRepository extends JpaRepository<Player, Long> {
    List<Player> findByOwnerIdAndTeamOrderByPriceDesc(String ownerId, String team);
    List<Player> findByOwnerIdAndTeamOrderByPriceAsc(String ownerId, String team);
    List<Player> findByOwnerIdAndStatusNotIgnoreCaseOrderByPriceDesc(String ownerId, String status);
    List<Player> findByOwnerIdAndStatusIgnoreCaseOrderByPriceDesc(String ownerId, String status);

    @Query("SELECT DISTINCT p.team FROM Player p WHERE p.ownerId = :ownerId AND p.team IS NOT NULL AND p.team <> 'UNSOLD' ORDER BY p.team")
    List<String> findAllDistinctTeamsByOwner(@Param("ownerId") String ownerId);
}
