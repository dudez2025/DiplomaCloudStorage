package com.cloudstorage.repository;

import com.cloudstorage.model.FileEntity;
import com.cloudstorage.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FileEntityRepository extends JpaRepository<FileEntity, Long> {
    List<FileEntity> findByUser(User user);
    Optional<FileEntity> findByUserAndFilename(User user, String filename);
    boolean existsByUserAndFilename(User user, String filename);
    void deleteByUserAndFilename(User user, String filename);
}