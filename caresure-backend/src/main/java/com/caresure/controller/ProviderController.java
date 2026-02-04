package com.caresure.controller;

import com.caresure.dto.PageResponse;
import com.caresure.entity.Provider;
import com.caresure.service.ProviderService;
import com.caresure.service.ProviderService.ProviderDTO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/providers")
@RequiredArgsConstructor
public class ProviderController {

    private final ProviderService providerService;

    @PostMapping
    public ResponseEntity<ProviderDTO.Response> registerProvider(
            @Valid @RequestBody ProviderDTO.RegisterRequest request) {
        ProviderDTO.Response response = providerService.registerProvider(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{providerId}")
    public ResponseEntity<ProviderDTO.Response> getProvider(@PathVariable String providerId) {
        return ResponseEntity.ok(providerService.getProvider(providerId));
    }

    @GetMapping
    public ResponseEntity<PageResponse<ProviderDTO.Response>> listProviders(
            @RequestParam(required = false) Provider.ProviderType type,
            @RequestParam(defaultValue = "false") boolean inNetworkOnly,
            @RequestParam(required = false) String city,
            @RequestParam(required = false) String state,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int pageSize) {
        return ResponseEntity.ok(providerService.listProviders(type, inNetworkOnly, city, state, page, pageSize));
    }

    @PutMapping("/{providerId}")
    public ResponseEntity<ProviderDTO.Response> updateProvider(
            @PathVariable String providerId,
            @Valid @RequestBody ProviderDTO.UpdateRequest request) {
        return ResponseEntity.ok(providerService.updateProvider(providerId, request));
    }

    @DeleteMapping("/{providerId}")
    public ResponseEntity<Void> deactivateProvider(@PathVariable String providerId) {
        providerService.deactivateProvider(providerId);
        return ResponseEntity.noContent().build();
    }
}
