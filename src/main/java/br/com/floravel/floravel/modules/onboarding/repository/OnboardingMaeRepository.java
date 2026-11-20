package br.com.floravel.floravel.modules.onboarding.repository;

import br.com.floravel.floravel.modules.onboarding.model.OnboardingMae;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface OnboardingMaeRepository extends JpaRepository<OnboardingMae, String> {
    Optional<OnboardingMae> findByMaeId(String maeId);
    boolean existsByMaeId(String maeId);
}
