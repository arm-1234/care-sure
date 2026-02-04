package com.caresure.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "providers")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Provider {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(nullable = false)
    private String name;

    @Column(unique = true)
    private String npiNumber;

    private String taxId;

    @Enumerated(EnumType.STRING)
    private ProviderType type;

    private boolean inNetwork;

    @Embedded
    private Address address;

    private String phone;
    private String email;
    private boolean active;

    public enum ProviderType {
        HOSPITAL, CLINIC, PHARMACY, LABORATORY, IMAGING_CENTER
    }
}
