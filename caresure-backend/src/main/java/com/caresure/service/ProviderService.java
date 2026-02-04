package com.caresure.service;

import com.caresure.dto.AddressDTO;
import com.caresure.dto.PageResponse;
import com.caresure.entity.Address;
import com.caresure.entity.Provider;
import com.caresure.repository.ProviderRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProviderService {

    private final ProviderRepository providerRepository;

    @Transactional
    public ProviderDTO.Response registerProvider(ProviderDTO.RegisterRequest request) {
        Provider provider = Provider.builder()
                .name(request.getName())
                .npiNumber(request.getNpiNumber())
                .taxId(request.getTaxId())
                .type(request.getType())
                .inNetwork(request.isInNetwork())
                .address(mapToAddress(request.getAddress()))
                .phone(request.getPhone())
                .email(request.getEmail())
                .active(true)
                .build();

        return mapToResponse(providerRepository.save(provider));
    }

    @Transactional(readOnly = true)
    public ProviderDTO.Response getProvider(String providerId) {
        Provider provider = providerRepository.findById(providerId)
                .orElseThrow(() -> new EntityNotFoundException("Provider not found"));
        return mapToResponse(provider);
    }

    @Transactional(readOnly = true)
    public PageResponse<ProviderDTO.Response> listProviders(Provider.ProviderType type, boolean inNetworkOnly,
            String city, String state, int page, int pageSize) {
        PageRequest pageRequest = PageRequest.of(page, pageSize);
        Page<Provider> providers;

        if (type != null && inNetworkOnly) {
            providers = providerRepository.findByTypeAndInNetworkTrue(type, pageRequest);
        } else if (type != null) {
            providers = providerRepository.findByType(type, pageRequest);
        } else if (inNetworkOnly) {
            providers = providerRepository.findByInNetworkTrue(pageRequest);
        } else if (city != null && state != null) {
            providers = providerRepository.findByAddressCityAndAddressState(city, state, pageRequest);
        } else {
            providers = providerRepository.findAll(pageRequest);
        }

        List<ProviderDTO.Response> content = providers.getContent().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());

        return PageResponse.<ProviderDTO.Response>builder()
                .content(content)
                .page(page)
                .pageSize(pageSize)
                .totalElements(providers.getTotalElements())
                .totalPages(providers.getTotalPages())
                .build();
    }

    @Transactional
    public ProviderDTO.Response updateProvider(String providerId, ProviderDTO.UpdateRequest request) {
        Provider provider = providerRepository.findById(providerId)
                .orElseThrow(() -> new EntityNotFoundException("Provider not found"));

        if (request.getName() != null)
            provider.setName(request.getName());
        if (request.getAddress() != null)
            provider.setAddress(mapToAddress(request.getAddress()));
        if (request.getPhone() != null)
            provider.setPhone(request.getPhone());
        if (request.getEmail() != null)
            provider.setEmail(request.getEmail());
        provider.setInNetwork(request.isInNetwork());

        return mapToResponse(providerRepository.save(provider));
    }

    @Transactional
    public void deactivateProvider(String providerId) {
        Provider provider = providerRepository.findById(providerId)
                .orElseThrow(() -> new EntityNotFoundException("Provider not found"));
        provider.setActive(false);
        providerRepository.save(provider);
    }

    private Address mapToAddress(AddressDTO dto) {
        if (dto == null)
            return null;
        return Address.builder()
                .line1(dto.getLine1())
                .line2(dto.getLine2())
                .city(dto.getCity())
                .state(dto.getState())
                .postalCode(dto.getPostalCode())
                .country(dto.getCountry())
                .build();
    }

    private ProviderDTO.Response mapToResponse(Provider provider) {
        AddressDTO addressDTO = null;
        if (provider.getAddress() != null) {
            addressDTO = AddressDTO.builder()
                    .line1(provider.getAddress().getLine1())
                    .line2(provider.getAddress().getLine2())
                    .city(provider.getAddress().getCity())
                    .state(provider.getAddress().getState())
                    .postalCode(provider.getAddress().getPostalCode())
                    .country(provider.getAddress().getCountry())
                    .build();
        }

        return ProviderDTO.Response.builder()
                .id(provider.getId())
                .name(provider.getName())
                .npiNumber(provider.getNpiNumber())
                .taxId(provider.getTaxId())
                .type(provider.getType())
                .inNetwork(provider.isInNetwork())
                .address(addressDTO)
                .phone(provider.getPhone())
                .email(provider.getEmail())
                .active(provider.isActive())
                .build();
    }

    public static class ProviderDTO {

        @Getter
        @Setter
        @NoArgsConstructor
        @AllArgsConstructor
        @Builder
        public static class RegisterRequest {
            private String name;
            private String npiNumber;
            private String taxId;
            private Provider.ProviderType type;
            private boolean inNetwork;
            private AddressDTO address;
            private String phone;
            private String email;
        }

        @Getter
        @Setter
        @NoArgsConstructor
        @AllArgsConstructor
        @Builder
        public static class UpdateRequest {
            private String name;
            private AddressDTO address;
            private String phone;
            private String email;
            private boolean inNetwork;
        }

        @Getter
        @Setter
        @NoArgsConstructor
        @AllArgsConstructor
        @Builder
        public static class Response {
            private String id;
            private String name;
            private String npiNumber;
            private String taxId;
            private Provider.ProviderType type;
            private boolean inNetwork;
            private AddressDTO address;
            private String phone;
            private String email;
            private boolean active;
        }
    }
}
