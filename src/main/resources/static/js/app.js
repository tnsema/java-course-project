document.documentElement.classList.add('js');

const storedTheme = localStorage.getItem('abii.theme');
if (storedTheme === 'dark' || storedTheme === 'light') {
    document.documentElement.dataset.theme = storedTheme;
}

document.querySelectorAll('[data-password-toggle]').forEach((button) => {
    button.addEventListener('click', () => {
        const input = document.getElementById(button.dataset.passwordToggle);
        const icon = button.querySelector('i');

        if (!input || !icon) {
            return;
        }

        const isHidden = input.type === 'password';
        input.type = isHidden ? 'text' : 'password';
        button.setAttribute('aria-label', isHidden ? 'Hide password' : 'Show password');
        icon.classList.toggle('bi-eye', !isHidden);
        icon.classList.toggle('bi-eye-slash', isHidden);
    });
});

const settingsTabs = document.querySelectorAll('[data-settings-tab]');
const settingsPanels = document.querySelectorAll('[data-settings-panel]');
if (settingsTabs.length && settingsPanels.length) {
    const allowedTabs = [...settingsPanels].map((panel) => panel.dataset.settingsPanel);
    const requestedTab = new URLSearchParams(window.location.search).get('tab');
    const initialTab = allowedTabs.includes(requestedTab) ? requestedTab : 'account';

    const activateSettingsTab = (tabName, updateUrl = true) => {
        settingsTabs.forEach((tab) => {
            const active = tab.dataset.settingsTab === tabName;
            tab.classList.toggle('active', active);
            tab.setAttribute('aria-selected', String(active));
        });
        settingsPanels.forEach((panel) => {
            panel.hidden = panel.dataset.settingsPanel !== tabName;
        });
        if (updateUrl) {
            const url = new URL(window.location.href);
            url.searchParams.set('tab', tabName);
            history.replaceState({}, '', url);
        }
    };

    settingsTabs.forEach((tab) => {
        tab.addEventListener('click', () => activateSettingsTab(tab.dataset.settingsTab));
    });
    activateSettingsTab(initialTab, false);
}

document.querySelectorAll('[data-copy-recovery]').forEach((button) => {
    button.addEventListener('click', async () => {
        const codes = [...document.querySelectorAll('#recoveryCodes code')]
            .map((code) => code.textContent.trim()).join('\n');
        if (!codes) return;
        await navigator.clipboard.writeText(codes);
        const original = button.innerHTML;
        button.innerHTML = '<i class="bi bi-check2"></i> Copied';
        setTimeout(() => { button.innerHTML = original; }, 1800);
    });
});

const profilePictureInput = document.querySelector('[data-profile-picture-input]');
const profileCropper = document.querySelector('[data-profile-cropper]');
const profileCanvas = document.querySelector('[data-profile-crop-canvas]');
const profileSaveButton = document.querySelector('[data-profile-crop-save]');
const profileCancelButton = document.querySelector('[data-profile-crop-cancel]');
const profileMessage = document.querySelector('[data-profile-picture-message]');
const profileLoader = document.querySelector('[data-profile-picture-loader]');
const profilePictureForm = document.getElementById('profilePictureForm');
let profilePictureBlob = null;

if (profilePictureInput && profileCropper && profileCanvas && profileSaveButton && profilePictureForm) {
    const setProfileMessage = (message, type = '') => {
        if (!profileMessage) return;
        profileMessage.textContent = message;
        profileMessage.classList.toggle('error', type === 'error');
        profileMessage.classList.toggle('success', type === 'success');
    };

    const drawSquarePreview = (image) => {
        const context = profileCanvas.getContext('2d');
        const size = Math.min(image.naturalWidth, image.naturalHeight);
        const sx = Math.floor((image.naturalWidth - size) / 2);
        const sy = Math.floor((image.naturalHeight - size) / 2);
        context.clearRect(0, 0, profileCanvas.width, profileCanvas.height);
        context.drawImage(image, sx, sy, size, size, 0, 0, profileCanvas.width, profileCanvas.height);
    };

    profilePictureInput.addEventListener('change', () => {
        const file = profilePictureInput.files?.[0];
        profilePictureBlob = null;
        if (!file) return;
        if (!['image/png', 'image/jpeg'].includes(file.type)) {
            setProfileMessage('Use a PNG or JPG image.', 'error');
            profilePictureInput.value = '';
            return;
        }
        if (file.size > 4 * 1024 * 1024) {
            setProfileMessage('Profile picture must be 4MB or smaller.', 'error');
            profilePictureInput.value = '';
            return;
        }

        const image = new Image();
        image.onload = () => {
            URL.revokeObjectURL(image.src);
            drawSquarePreview(image);
            profileCropper.hidden = false;
            setProfileMessage('Preview ready. Upload when you are happy with the square crop.');
            profileCanvas.toBlob((blob) => {
                profilePictureBlob = blob;
            }, 'image/png', 0.92);
        };
        image.onerror = () => {
            setProfileMessage('That image could not be opened. Try another file.', 'error');
            profilePictureInput.value = '';
        };
        image.src = URL.createObjectURL(file);
    });

    profileCancelButton?.addEventListener('click', () => {
        profilePictureInput.value = '';
        profilePictureBlob = null;
        profileCropper.hidden = true;
        setProfileMessage('');
    });

    profileSaveButton.addEventListener('click', async () => {
        if (!profilePictureBlob) {
            setProfileMessage('Choose an image first.', 'error');
            return;
        }

        const formData = new FormData();
        formData.append('profilePicture', profilePictureBlob, 'pp.png');
        const csrfInput = profilePictureForm.querySelector('input[type="hidden"]');
        if (csrfInput?.name && csrfInput?.value) {
            formData.append(csrfInput.name, csrfInput.value);
        }

        profileLoader?.classList.add('loading');
        profileSaveButton.disabled = true;
        setProfileMessage('Uploading profile picture...');
        try {
            const response = await fetch(profilePictureForm.action, {
                method: 'POST',
                body: formData,
                headers: { 'Accept': 'application/json' }
            });
            const result = await response.json().catch(() => ({}));
            if (!response.ok) {
                throw new Error(result.message || 'Upload failed. Try another image.');
            }

            const freshUrl = `${result.url}?v=${Date.now()}`;
            document.querySelectorAll('[data-profile-picture-preview]').forEach((preview) => {
                if (preview.tagName === 'IMG') {
                    preview.src = freshUrl;
                } else {
                    const img = document.createElement('img');
                    img.src = freshUrl;
                    img.alt = 'Profile picture';
                    img.className = 'profile-picture-preview';
                    img.dataset.profilePicturePreview = '';
                    preview.replaceWith(img);
                }
            });
            document.querySelectorAll('.account-avatar-img, .settings-avatar img').forEach((image) => {
                image.src = freshUrl;
            });
            document.querySelectorAll('.account-avatar, .settings-avatar').forEach((avatar) => {
                if (!avatar.querySelector('img')) {
                    avatar.innerHTML = '';
                    const img = document.createElement('img');
                    img.src = freshUrl;
                    img.alt = '';
                    img.className = avatar.classList.contains('account-avatar') ? 'account-avatar-img' : '';
                    avatar.appendChild(img);
                }
            });
            profileCropper.hidden = true;
            profilePictureInput.value = '';
            profilePictureBlob = null;
            setProfileMessage('Profile picture updated.', 'success');
        } catch (error) {
            setProfileMessage(error.message, 'error');
        } finally {
            profileLoader?.classList.remove('loading');
            profileSaveButton.disabled = false;
        }
    });
}

document.querySelectorAll('[data-table-search]').forEach((input) => {
    const table = document.getElementById(input.dataset.tableSearch);
    if (!table) return;
    const rows = [...table.querySelectorAll('tbody tr')].filter((row) => !row.querySelector('.abii-empty-state'));
    input.addEventListener('input', () => {
        const query = input.value.trim().toLowerCase();
        rows.forEach((row) => {
            row.hidden = query.length > 0 && !row.textContent.toLowerCase().includes(query);
        });
    });
});
