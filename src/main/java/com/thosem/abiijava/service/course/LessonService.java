package com.thosem.abiijava.service.course;

import com.thosem.abiijava.dto.course.LessonRequest;
import com.thosem.abiijava.entity.auth.User;
import com.thosem.abiijava.entity.course.Course;
import com.thosem.abiijava.entity.course.CourseModule;
import com.thosem.abiijava.entity.course.Lesson;
import com.thosem.abiijava.enums.course.LessonType;
import com.thosem.abiijava.exception.BadRequestException;
import com.thosem.abiijava.exception.ResourceNotFoundException;
import com.thosem.abiijava.repository.course.CourseModuleRepository;
import com.thosem.abiijava.repository.course.LessonRepository;
import com.thosem.abiijava.service.storage.FileStorageService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class LessonService {
    private final LessonRepository lessons;
    private final CourseModuleRepository modules;
    private final CourseService courseService;
    private final FileStorageService storage;
    public LessonService(LessonRepository lessons, CourseModuleRepository modules, CourseService courseService, FileStorageService storage) {
        this.lessons = lessons; this.modules = modules; this.courseService = courseService; this.storage = storage;
    }
    public Lesson byPublicId(UUID publicId) { return lessons.findByPublicId(publicId).orElseThrow(() -> new ResourceNotFoundException("Lesson not found.")); }
    public List<Lesson> byModule(CourseModule module) { return lessons.findByModuleOrderBySortOrderAsc(module); }
    public List<Lesson> byCourse(Course course) { return lessons.findByCourseOrdered(course); }
    public boolean allModulesHaveLessons(Course course) { return modules.findByCourseOrderBySortOrderAsc(course).stream().allMatch(module -> lessons.countByModule(module) > 0); }
    public long countByCourse(Course course) { return lessons.countByCourse(course); }
    @Transactional
    public Lesson create(User actor, UUID modulePublicId, LessonRequest request) {
        CourseModule module = modules.findByPublicId(modulePublicId).orElseThrow(() -> new ResourceNotFoundException("Module not found."));
        courseService.requireOwner(actor, module.getCourse());
        String mediaPath = null;
        String externalUrl = request.getExternalUrl();
        if (request.getLessonType() == LessonType.VIDEO_UPLOAD) {
            requireMedia(request, "Video lessons require a video file.");
            mediaPath = storage.storeLessonVideo(request.getMediaFile());
        }
        if (request.getLessonType() == LessonType.PDF_DOCUMENT) {
            requireMedia(request, "PDF lessons require a PDF file.");
            mediaPath = storage.storeLessonDocument(request.getMediaFile());
        }
        if (request.getLessonType() == LessonType.IMAGE) {
            requireMedia(request, "Image lessons require an image file.");
            mediaPath = storage.storeLessonImage(request.getMediaFile());
        }
        if (request.getLessonType() == LessonType.YOUTUBE_EMBED && (externalUrl == null || externalUrl.isBlank())) throw new BadRequestException("YouTube lessons require a URL.");
        if (request.getLessonType() == LessonType.RICH_TEXT && (request.getContentText() == null || request.getContentText().isBlank())) throw new BadRequestException("Rich text lessons require content.");
        Lesson lesson = new Lesson(module, request.getTitle().trim(), request.getDescription(), request.getLessonType(),
                request.getEstimatedDurationMinutes(), request.getContentText(), mediaPath, externalUrl, request.getSortOrder());
        lesson.publish();
        return lessons.save(lesson);
    }

    @Transactional
    public Lesson update(User actor, UUID lessonPublicId, LessonRequest request) {
        Lesson lesson = byPublicId(lessonPublicId);
        courseService.requireOwner(actor, lesson.getModule().getCourse());
        String mediaPath = mediaPathForUpdate(lesson, request);
        String externalUrl = request.getExternalUrl();
        if (request.getLessonType() == LessonType.YOUTUBE_EMBED && (externalUrl == null || externalUrl.isBlank())) throw new BadRequestException("YouTube lessons require a URL.");
        if (request.getLessonType() == LessonType.RICH_TEXT && (request.getContentText() == null || request.getContentText().isBlank())) throw new BadRequestException("Rich text lessons require content.");
        lesson.update(request.getTitle().trim(), request.getDescription(), request.getLessonType(),
                request.getEstimatedDurationMinutes(), request.getContentText(), mediaPath, externalUrl, request.getSortOrder());
        return lessons.save(lesson);
    }

    public LessonRequest toRequest(Lesson lesson) {
        LessonRequest request = new LessonRequest();
        request.setTitle(lesson.getTitle());
        request.setDescription(lesson.getDescription());
        request.setLessonType(lesson.getLessonType());
        request.setEstimatedDurationMinutes(lesson.getEstimatedDurationMinutes());
        request.setContentText(lesson.getContentText());
        request.setExternalUrl(lesson.getExternalUrl());
        request.setSortOrder(lesson.getSortOrder());
        return request;
    }

    private String mediaPathForUpdate(Lesson lesson, LessonRequest request) {
        if (request.getLessonType() == LessonType.VIDEO_UPLOAD) {
            if (hasMedia(request)) return storage.storeLessonVideo(request.getMediaFile());
            if (lesson.getLessonType() == LessonType.VIDEO_UPLOAD && lesson.getMediaPath() != null) return lesson.getMediaPath();
            throw new BadRequestException("Video lessons require a video file.");
        }
        if (request.getLessonType() == LessonType.PDF_DOCUMENT) {
            if (hasMedia(request)) return storage.storeLessonDocument(request.getMediaFile());
            if (lesson.getLessonType() == LessonType.PDF_DOCUMENT && lesson.getMediaPath() != null) return lesson.getMediaPath();
            throw new BadRequestException("PDF lessons require a PDF file.");
        }
        if (request.getLessonType() == LessonType.IMAGE) {
            if (hasMedia(request)) return storage.storeLessonImage(request.getMediaFile());
            if (lesson.getLessonType() == LessonType.IMAGE && lesson.getMediaPath() != null) return lesson.getMediaPath();
            throw new BadRequestException("Image lessons require an image file.");
        }
        return null;
    }

    private void requireMedia(LessonRequest request, String message) {
        if (!hasMedia(request)) {
            throw new BadRequestException(message);
        }
    }

    private boolean hasMedia(LessonRequest request) {
        return request.getMediaFile() != null && !request.getMediaFile().isEmpty();
    }
}
