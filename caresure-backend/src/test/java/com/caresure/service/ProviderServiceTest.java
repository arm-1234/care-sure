package com.caresure.service;

import com.caresure.entity.Address;
import com.caresure.entity.Provider;
import com.caresure.repository.ProviderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ProviderService Tests")
class ProviderServiceTest {

    @Mock
    private ProviderRepository providerRepository;

    @InjectMocks
    private ProviderService providerService;

    private Provider sampleProvider;

    @BeforeEach
    void setUp() {
        sampleProvider = Provider.builder()
                .id("provider-123")
                .name("City Hospital")
                .npiNumber("1234567890")
                .taxId("TAX123")
                .type(Provider.ProviderType.HOSPITAL)
                .inNetwork(true)
                .active(true)
                .phone("+911234567890")
                .email("info@cityhospital.com")
                .address(Address.builder()
                        .line1("123 Medical Lane")
                        .city("Mumbai")
                        .state("Maharashtra")
                        .postalCode("400001")
                        .country("India")
                        .build())
                .build();
    }

    @Nested
    @DisplayName("Provider Registration Tests")
    class ProviderRegistrationTests {

        @Test
        @DisplayName("Should register new provider successfully")
        void shouldRegisterNewProvider() {
            // Given
            when(providerRepository.save(any(Provider.class))).thenAnswer(i -> {
                Provider p = i.getArgument(0);
                p.setId("new-provider-id");
                return p;
            });

            ProviderService.ProviderDTO.RegisterRequest request = ProviderService.ProviderDTO.RegisterRequest.builder()
                    .name("New Hospital")
                    .npiNumber("1234567890")
                    .taxId("TAX456")
                    .type(Provider.ProviderType.HOSPITAL)
                    .inNetwork(true)
                    .phone("+919876543210")
                    .email("new@hospital.com")
                    .build();

            // When
            ProviderService.ProviderDTO.Response response = providerService.registerProvider(request);

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getName()).isEqualTo("New Hospital");
            assertThat(response.isActive()).isTrue();
            verify(providerRepository).save(any(Provider.class));
        }
    }

    @Nested
    @DisplayName("Get Provider Tests")
    class GetProviderTests {

        @Test
        @DisplayName("Should return provider by ID")
        void shouldReturnProviderById() {
            // Given
            when(providerRepository.findById("provider-123")).thenReturn(Optional.of(sampleProvider));

            // When
            ProviderService.ProviderDTO.Response response = providerService.getProvider("provider-123");

            // Then
            assertThat(response).isNotNull();
            assertThat(response.getId()).isEqualTo("provider-123");
            assertThat(response.getName()).isEqualTo("City Hospital");
            assertThat(response.isInNetwork()).isTrue();
        }

        @Test
        @DisplayName("Should throw exception for non-existent provider")
        void shouldThrowExceptionForNonExistentProvider() {
            // Given
            when(providerRepository.findById("non-existent")).thenReturn(Optional.empty());

            // When/Then
            assertThatThrownBy(() -> providerService.getProvider("non-existent"))
                    .isInstanceOf(RuntimeException.class);
        }
    }

    @Nested
    @DisplayName("List Providers Tests")
    class ListProvidersTests {

        @Test
        @DisplayName("Should return all providers when no filters")
        void shouldReturnAllProviders() {
            // Given
            Page<Provider> providerPage = new PageImpl<>(List.of(sampleProvider));
            when(providerRepository.findAll(any(Pageable.class))).thenReturn(providerPage);

            // When
            var response = providerService.listProviders(null, false, null, null, 0, 10);

            // Then
            assertThat(response.getContent()).hasSize(1);
            assertThat(response.getTotalElements()).isEqualTo(1);
        }

        @Test
        @DisplayName("Should filter by provider type")
        void shouldFilterByProviderType() {
            // Given
            Page<Provider> providerPage = new PageImpl<>(List.of(sampleProvider));
            when(providerRepository.findByType(eq(Provider.ProviderType.HOSPITAL), any(Pageable.class)))
                    .thenReturn(providerPage);

            // When
            var response = providerService.listProviders(Provider.ProviderType.HOSPITAL, false, null, null, 0, 10);

            // Then
            assertThat(response.getContent()).hasSize(1);
            verify(providerRepository).findByType(eq(Provider.ProviderType.HOSPITAL), any(Pageable.class));
        }

        @Test
        @DisplayName("Should filter by in-network status")
        void shouldFilterByInNetworkStatus() {
            // Given
            Page<Provider> providerPage = new PageImpl<>(List.of(sampleProvider));
            when(providerRepository.findByInNetworkTrue(any(Pageable.class))).thenReturn(providerPage);

            // When
            var response = providerService.listProviders(null, true, null, null, 0, 10);

            // Then
            assertThat(response.getContent()).hasSize(1);
            verify(providerRepository).findByInNetworkTrue(any(Pageable.class));
        }
    }

    @Nested
    @DisplayName("Update Provider Tests")
    class UpdateProviderTests {

        @Test
        @DisplayName("Should update provider name")
        void shouldUpdateProviderName() {
            // Given
            when(providerRepository.findById("provider-123")).thenReturn(Optional.of(sampleProvider));
            when(providerRepository.save(any(Provider.class))).thenAnswer(i -> i.getArgument(0));

            ProviderService.ProviderDTO.UpdateRequest request = ProviderService.ProviderDTO.UpdateRequest.builder()
                    .name("Updated Hospital Name")
                    .build();

            // When
            ProviderService.ProviderDTO.Response response = providerService.updateProvider("provider-123", request);

            // Then
            assertThat(response.getName()).isEqualTo("Updated Hospital Name");
            verify(providerRepository).save(sampleProvider);
        }
    }

    @Nested
    @DisplayName("Deactivate Provider Tests")
    class DeactivateProviderTests {

        @Test
        @DisplayName("Should deactivate active provider")
        void shouldDeactivateActiveProvider() {
            // Given
            when(providerRepository.findById("provider-123")).thenReturn(Optional.of(sampleProvider));
            when(providerRepository.save(any(Provider.class))).thenAnswer(i -> i.getArgument(0));

            // When
            providerService.deactivateProvider("provider-123");

            // Then
            assertThat(sampleProvider.isActive()).isFalse();
            verify(providerRepository).save(sampleProvider);
        }
    }

    @Nested
    @DisplayName("Provider Type Tests")
    class ProviderTypeTests {

        @Test
        @DisplayName("Should support all provider types")
        void shouldSupportAllProviderTypes() {
            // When/Then - Check actual provider types from entity
            assertThat(Provider.ProviderType.values())
                    .containsExactly(
                            Provider.ProviderType.HOSPITAL,
                            Provider.ProviderType.CLINIC,
                            Provider.ProviderType.PHARMACY,
                            Provider.ProviderType.LABORATORY,
                            Provider.ProviderType.IMAGING_CENTER);
        }
    }
}
