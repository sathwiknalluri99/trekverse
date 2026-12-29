package com.trekverse.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.trekverse.entity.SupportSettings;

@Repository
public interface SupportSettingsRepository
        extends JpaRepository<SupportSettings, Long> {
}