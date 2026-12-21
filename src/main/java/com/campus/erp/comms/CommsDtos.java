package com.campus.erp.comms;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;
import java.util.List;

public final class CommsDtos {
    private CommsDtos() {
    }

    public record NoticeRequest(@NotBlank String title, @NotBlank String body, @NotBlank String audienceType, Long sectionId, String roleCode, List<Long> userIds) {
    }

    public record NoticeResponse(Long id, String title, String body, String audienceType, OffsetDateTime createdAt, boolean hasFile) {
    }

    public record MenuRequest(@NotBlank String group, @NotBlank String title, @NotNull Integer sortOrder, String body) {
    }

    public record MenuResponse(Long id, String group, String title, int sortOrder, String body, boolean hasFile) {
    }

    public record MessageRequest(@NotNull Long studentId, @NotBlank String subject, @NotBlank String body, Long teacherEmployeeId, boolean draft) {
    }

    public record ReplyRequest(@NotBlank String body) {
    }

    public record MessageResponse(Long id, Long studentId, String folder, String subject, String body, String senderName, OffsetDateTime sentAt) {
    }

    public record NotificationResponse(
            Long id,
            Long noticeId,
            String title,
            String body,
            String status,
            OffsetDateTime createdAt
    ) {
    }
}
