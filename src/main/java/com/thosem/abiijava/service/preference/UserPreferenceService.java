package com.thosem.abiijava.service.preference;

import com.thosem.abiijava.constant.LanguageCode;
import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.preference.UserPreference;
import com.thosem.abiijava.enums.PreferredCommunicationChannel;
import com.thosem.abiijava.enums.ThemeMode;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.repository.preference.UserPreferenceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserPreferenceService {

    private final UserPreferenceRepository userPreferenceRepository;

    public UserPreferenceService(UserPreferenceRepository userPreferenceRepository) {
        this.userPreferenceRepository = userPreferenceRepository;
    }

    @Transactional
    public UserPreference createDefaultPreferences(User user) {
        return userPreferenceRepository.findByUser(user)
                .orElseGet(() -> userPreferenceRepository.save(new UserPreference(user)));
    }

    @Transactional
    public UserPreference updateLanguage(User user, String languageCode) {
        if (!LanguageCode.isSupported(languageCode)) {
            throw new BadRequestException("Unsupported language code.");
        }
        UserPreference preference = createDefaultPreferences(user);
        preference.updateLanguageCode(languageCode);
        return userPreferenceRepository.save(preference);
    }

    @Transactional
    public UserPreference updateTheme(User user, ThemeMode themeMode) {
        UserPreference preference = createDefaultPreferences(user);
        preference.updateThemeMode(themeMode);
        return userPreferenceRepository.save(preference);
    }

    @Transactional
    public UserPreference updateCommunicationChannel(User user, PreferredCommunicationChannel communicationChannel) {
        UserPreference preference = createDefaultPreferences(user);
        preference.updateCommunicationChannel(communicationChannel);
        return userPreferenceRepository.save(preference);
    }
}
