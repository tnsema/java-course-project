package com.thosem.abiijava.service.account;

import com.thosem.abiijava.entity.auth.Profile;
import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.auth.ProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class ProfilePictureService {

    private static final long MAX_BYTES = 4L * 1024L * 1024L;
    private static final int OUTPUT_SIZE = 512;
    private static final Path SOURCE_UPLOAD_ROOT = Path.of("src", "main", "resources", "static", "uploads").toAbsolutePath().normalize();
    private static final Path RUNTIME_UPLOAD_ROOT = Path.of("target", "classes", "static", "uploads").toAbsolutePath().normalize();

    private final ProfileRepository profileRepository;

    public ProfilePictureService(ProfileRepository profileRepository) {
        this.profileRepository = profileRepository;
    }

    @Transactional
    public String upload(User user, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Choose a profile picture to upload.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BadRequestException("Profile picture must be 4MB or smaller.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !(contentType.equals("image/png") || contentType.equals("image/jpeg"))) {
            throw new BadRequestException("Profile picture must be a PNG or JPG image.");
        }

        Profile profile = profileRepository.findByUser(user)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found."));

        try {
            BufferedImage source = ImageIO.read(file.getInputStream());
            if (source == null) {
                throw new BadRequestException("The uploaded file is not a valid image.");
            }
            if (source.getWidth() < 96 || source.getHeight() < 96) {
                throw new BadRequestException("Profile picture must be at least 96×96 pixels.");
            }

            BufferedImage square = toSquarePng(source);
            writeProfilePicture(square, SOURCE_UPLOAD_ROOT, user.getPublicId().toString());
            if (Files.exists(RUNTIME_UPLOAD_ROOT.getParent())) {
                writeProfilePicture(square, RUNTIME_UPLOAD_ROOT, user.getPublicId().toString());
            }

            String publicPath = "/uploads/" + user.getPublicId() + "/pp.png";
            profile.updateProfilePicture(publicPath);
            profileRepository.save(profile);
            return publicPath;
        } catch (IOException ex) {
            throw new BadRequestException("We could not save that profile picture. Try another image.");
        }
    }

    private BufferedImage toSquarePng(BufferedImage source) {
        int cropSize = Math.min(source.getWidth(), source.getHeight());
        int cropX = (source.getWidth() - cropSize) / 2;
        int cropY = (source.getHeight() - cropSize) / 2;
        BufferedImage output = new BufferedImage(OUTPUT_SIZE, OUTPUT_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = output.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.drawImage(source, 0, 0, OUTPUT_SIZE, OUTPUT_SIZE, cropX, cropY, cropX + cropSize, cropY + cropSize, null);
        graphics.dispose();
        return output;
    }

    private void writeProfilePicture(BufferedImage image, Path uploadRoot, String userPublicId) throws IOException {
        Path userDir = uploadRoot.resolve(userPublicId).normalize();
        if (!userDir.startsWith(uploadRoot)) {
            throw new BadRequestException("Invalid upload path.");
        }
        Files.createDirectories(userDir);
        ImageIO.write(image, "png", userDir.resolve("pp.png").toFile());
    }
}
