package com.fiscalimplify.fiscalimplify.domain.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

/**
 * Entidade responsável por armazenar os dados das empresas cadastradas no sistema
 * e na Nuvem Fiscal (CNPJ, razão social, IE, UF, município, CRT).
 *
 * @author Fiscalimplify
 * @version 1.0
 */
@Entity(name = "LegacyCompany")
@Table(name = "company", indexes = {
        @Index(name = "ix_company_cnpj", columnList = "cnpj"),
        @Index(name = "ix_company_legal_name", columnList = "legal_name"),
        @Index(name = "ix_company_trade_name", columnList = "trade_name"),
        @Index(name = "ix_company_state_registration", columnList = "state_registration"),
        @Index(name = "ix_company_state", columnList = "state"),
        @Index(name = "ix_company_city_code", columnList = "city_code"),
        @Index(name = "ix_company_tax_regime_code", columnList = "tax_regime_code"),
        @Index(name = "ix_company_registrada_nuvem", columnList = "registrada_nuvem"),
        @Index(name = "ix_company_created_at", columnList = "created_at"),
        @Index(name = "ix_company_updated_at", columnList = "updated_at")
})
@Getter
@Setter
public class Company {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 14)
    private String cnpj;

    @Column(nullable = false, name = "legal_name", length = 200)
    private String razaoSocial;

    @Column(name = "trade_name", length = 200)
    private String nomeFantasia;

    @Column(name = "state_registration", length = 14)
    private String inscricaoEstadual;

    @Column(name = "state", length = 2)
    private String uf;

    @Column(name = "city_code", length = 7)
    private String codigoMunicipio;

    @Column(name = "city_name", length = 100)
    private String nomeMunicipio;

    @Column(name = "tax_regime_code")
    private Integer crt;

    @Column(nullable = false, name = "registrada_nuvem")
    private Boolean registradaNuvem = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant criadoEm;

    @Column(name = "updated_at")
    private Instant atualizadoEm;

    @PrePersist
    protected void onCreate() {
        criadoEm = Instant.now();
        atualizadoEm = criadoEm;
    }

    @PreUpdate
    protected void onUpdate() {
        atualizadoEm = Instant.now();
    }
}
