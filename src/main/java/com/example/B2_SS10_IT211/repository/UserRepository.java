package com.example.B2_SS10_IT211.repository;

import com.example.B2_SS10_IT211.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
}
