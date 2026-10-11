package com.fris.begems.framework;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Seeded reference data (NCCG 2018, CBN 2023) — organisations choose one, but can't edit them. */
@Entity
@Table(name = "frameworks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Framework {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String version;

    @Column(name = "effective_date")
    private LocalDate effectiveDate;

    /** Whether organisations can choose this framework. */
    @Column(name = "is_active", nullable = false)
    private boolean active;

    private String description;

    /** Content still awaiting FRIS review; shown with a draft label. */
    @Column(name = "is_draft", nullable = false)
    private boolean draft;
}
