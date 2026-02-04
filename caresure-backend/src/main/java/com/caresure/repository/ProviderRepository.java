package com.caresure.repository;

import com.caresure.entity.Provider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ProviderRepository extends JpaRepository<Provider, String> {

    Optional<Provider> findByNpiNumber(String npiNumber);

    Page<Provider> findByType(Provider.ProviderType type, Pageable pageable);

    Page<Provider> findByInNetworkTrue(Pageable pageable);

    Page<Provider> findByTypeAndInNetworkTrue(Provider.ProviderType type, Pageable pageable);

    Page<Provider> findByAddressCityAndAddressState(String city, String state, Pageable pageable);
}
