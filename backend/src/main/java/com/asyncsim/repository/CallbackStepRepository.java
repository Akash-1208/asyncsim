package com.asyncsim.repository;

import com.asyncsim.entity.CallbackStep;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CallbackStepRepository extends JpaRepository<CallbackStep, UUID> {
}
