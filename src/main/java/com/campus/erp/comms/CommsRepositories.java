package com.campus.erp.comms;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

interface NoticeRepository extends JpaRepository<Notice, Long> {
    List<Notice> findBySchoolIdOrderByCreatedAtDesc(Long schoolId);
}

interface NoticeTargetRepository extends JpaRepository<NoticeTarget, Long> {
    List<NoticeTarget> findByNoticeId(Long noticeId);
}

interface NoticeFileRepository extends JpaRepository<NoticeFile, Long> {
    List<NoticeFile> findByNoticeId(Long noticeId);
}

interface NotificationDeliveryRepository extends JpaRepository<NotificationDelivery, Long> {
    List<NotificationDelivery> findByUser_IdAndStatus(Long userId, String status);

    List<NotificationDelivery> findByUser_IdOrderByIdDesc(Long userId);
}

interface SchoolMenuRepository extends JpaRepository<SchoolMenuItem, Long> {
    List<SchoolMenuItem> findBySchoolIdOrderBySortOrderAsc(Long schoolId);
}

interface MailboxRepository extends JpaRepository<MailboxMessage, Long> {
    List<MailboxMessage> findByOwnerIdAndStudentIdAndFolderOrderByCreatedAtDesc(Long ownerId, Long studentId, String folder);
}
