package com.hireflow.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "candidates")
public class Candidate extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @Column(nullable = false, length = 190)
    private String email;

    @Column(length = 30)
    private String phone;

    @Column(length = 120)
    private String location;

    @Convert(converter = StringListConverter.class)
    @Column(nullable = false, columnDefinition = "text")
    private List<String> skills = new ArrayList<>();

    /** Read-only raw JSON text of the skills, used for LIKE searches. */
    @Column(name = "skills", insertable = false, updatable = false, columnDefinition = "text")
    private String skillsRaw;

    @Column(name = "experience_years", nullable = false, precision = 4, scale = 1)
    private BigDecimal experienceYears = BigDecimal.ZERO;

    @Column(length = 255)
    private String education;

    @Column(name = "linkedin_url", length = 255)
    private String linkedinUrl;

    @Column(name = "portfolio_url", length = 255)
    private String portfolioUrl;

    @Column(name = "github_url", length = 255)
    private String githubUrl;

    @Column(length = 200)
    private String headline;

    @Column(name = "current_designation", length = 160)
    private String currentDesignation;

    @Column(name = "previous_company", length = 160)
    private String previousCompany;

    @Column(name = "profile_photo_filename", length = 120)
    private String profilePhotoFilename;

    @Convert(converter = JsonMapListConverter.class)
    @Column(name = "work_experience", nullable = false, columnDefinition = "text")
    private List<Map<String, Object>> workExperience = new ArrayList<>();

    @Convert(converter = JsonMapListConverter.class)
    @Column(nullable = false, columnDefinition = "text")
    private List<Map<String, Object>> projects = new ArrayList<>();

    @Convert(converter = JsonMapListConverter.class)
    @Column(nullable = false, columnDefinition = "text")
    private List<Map<String, Object>> certifications = new ArrayList<>();

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", unique = true)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;
}
