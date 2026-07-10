package com.thosem.abiijava.service.storage;

import com.thosem.abiijava.exception.BadRequestException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {
    private static final Path SOURCE_ROOT = Path.of("src", "main", "resources", "static", "uploads").toAbsolutePath().normalize();
    private static final Path RUNTIME_ROOT = Path.of("target", "classes", "static", "uploads").toAbsolutePath().normalize();

    public String storeCourseImage(MultipartFile file) { return store(file, "courses/images", Set.of("jpg", "jpeg", "png", "webp"), 5 * 1024 * 1024L); }
    public String storeLessonVideo(MultipartFile file) { return store(file, "lessons/videos", Set.of("mp4", "webm"), 500 * 1024 * 1024L); }
    public String storeLessonDocument(MultipartFile file) { return store(file, "lessons/documents", Set.of("pdf"), 30 * 1024 * 1024L); }
    public String storeLessonImage(MultipartFile file) { return store(file, "lessons/images", Set.of("jpg", "jpeg", "png", "webp"), 10 * 1024 * 1024L); }
    public String storeLessonAttachment(MultipartFile file) { return store(file, "lessons/attachments", Set.of("pdf", "doc", "docx", "ppt", "pptx", "zip", "jpg", "jpeg", "png"), 50 * 1024 * 1024L); }
    public String storePaymentProof(MultipartFile file) { return store(file, "payments/proofs", Set.of("pdf", "jpg", "jpeg", "png"), 10 * 1024 * 1024L); }

    private String store(MultipartFile file, String folder, Set<String> allowedExtensions, long maxBytes) {
        if (file == null || file.isEmpty()) return null;
        if (file.getSize() > maxBytes) throw new BadRequestException("Uploaded file is too large.");
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        String extension = extension(original);
        if (!allowedExtensions.contains(extension)) throw new BadRequestException("Unsupported file type.");
        String fileName = UUID.randomUUID() + "." + extension;
        write(file, SOURCE_ROOT, folder, fileName);
        if (Files.exists(RUNTIME_ROOT.getParent())) write(file, RUNTIME_ROOT, folder, fileName);
        return "/uploads/" + folder + "/" + fileName;
    }

    private void write(MultipartFile file, Path root, String folder, String fileName) {
        try {
            Path directory = root.resolve(folder).normalize();
            if (!directory.startsWith(root)) throw new BadRequestException("Invalid upload path.");
            Files.createDirectories(directory);
            file.transferTo(directory.resolve(fileName));
        } catch (IOException ex) {
            throw new BadRequestException("Could not save uploaded file.");
        }
    }

    private String extension(String fileName) {
        int index = fileName.lastIndexOf('.');
        if (index < 0 || index == fileName.length() - 1) throw new BadRequestException("Uploaded file must have an extension.");
        return fileName.substring(index + 1).toLowerCase(Locale.ROOT);
    }
}
