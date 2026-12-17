package com.example.ipl_auction.repository;

import com.example.ipl_auction.entity.News;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NewsRepository extends JpaRepository<News, Long> {
    List<News> findAllByOrderByPublishDateDescIdDesc();
}
