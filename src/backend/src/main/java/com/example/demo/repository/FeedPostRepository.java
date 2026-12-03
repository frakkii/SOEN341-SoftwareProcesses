package com.example.demo.repository;

import com.example.demo.model.FeedPost;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FeedPostRepository extends JpaRepository<FeedPost, Long> {

    List<FeedPost> findAllByOrderByCreatedAtDescIdDesc(Pageable page);
}
