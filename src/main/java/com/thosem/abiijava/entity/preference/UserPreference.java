package com.thosem.abiijava.entity.preference;

import com.thosem.abiijava.constant.LanguageCode;
import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.enums.PreferredCommunicationChannel;
import com.thosem.abiijava.enums.ThemeMode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "user_preferences")
public class UserPreference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "public_id", nullable = false, unique = true, updatable = false)
    private UUID publicId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "language_code", nullable = false, length = 10)
    private String languageCode = LanguageCode.DEFAULT;

    @Enumerated(EnumType.STRING)
    @Column(name = "theme_mode", nullable = false, length = 20)
    private ThemeMode themeMode = ThemeMode.LIGHT;

    @Enumerated(EnumType.STRING)
    @Column(name = "communication_channel", nullable = false, length = 30)
    private PreferredCommunicationChannel communicationChannel = PreferredCommunicationChannel.EMAIL;

    @Column(name = "in_app_enabled", nullable = false)
    private boolean inAppEnabled = true;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected UserPreference() {
    }

    public UserPreference(User user) {
        this.user = user;
    }

    @PrePersist
    protected void onCreate() {
        this.publicId = UUID.randomUUID();
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.inAppEnabled = true;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
        this.inAppEnabled = true;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public String getLanguageCode() {
        return languageCode;
    }

    public ThemeMode getThemeMode() {
        return themeMode;
    }

    public PreferredCommunicationChannel getCommunicationChannel() {
        return communicationChannel;
    }

    public boolean isInAppEnabled() {
        return inAppEnabled;
    }

    public void updateLanguageCode(String languageCode) {
        this.languageCode = languageCode;
    }

    public void updateThemeMode(ThemeMode themeMode) {
        this.themeMode = themeMode;
    }

    public void updateCommunicationChannel(PreferredCommunicationChannel communicationChannel) {
        this.communicationChannel = communicationChannel;
    }
}
