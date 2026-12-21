package com.campus.erp.comms;

import com.campus.erp.academic.Section;
import com.campus.erp.academic.SectionRepository;
import com.campus.erp.admission.AdmissionService;
import com.campus.erp.admission.Enrollment;
import com.campus.erp.admission.Student;
import com.campus.erp.audit.AuditService;
import com.campus.erp.comms.CommsDtos.MenuRequest;
import com.campus.erp.comms.CommsDtos.MenuResponse;
import com.campus.erp.comms.CommsDtos.MessageRequest;
import com.campus.erp.comms.CommsDtos.MessageResponse;
import com.campus.erp.comms.CommsDtos.NoticeRequest;
import com.campus.erp.comms.CommsDtos.NoticeResponse;
import com.campus.erp.comms.CommsDtos.NotificationResponse;
import com.campus.erp.common.ApiException;
import com.campus.erp.files.FileStore;
import com.campus.erp.identity.Role;
import com.campus.erp.identity.RoleRepository;
import com.campus.erp.identity.UserAccount;
import com.campus.erp.identity.UserAccountRepository;
import com.campus.erp.people.Employee;
import com.campus.erp.people.EmployeeRepository;
import com.campus.erp.school.School;
import com.campus.erp.school.SchoolAccess;
import jakarta.persistence.EntityManager;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class CommsService {

    private final NoticeRepository notices;
    private final NoticeTargetRepository targets;
    private final NoticeFileRepository noticeFiles;
    private final NotificationDeliveryRepository deliveries;
    private final SchoolMenuRepository menus;
    private final MailboxRepository mailbox;
    private final SectionRepository sections;
    private final RoleRepository roles;
    private final UserAccountRepository users;
    private final EmployeeRepository employees;
    private final AdmissionService admissionService;
    private final FileStore files;
    private final AuditService auditService;
    private final SchoolAccess access;
    private final EntityManager entityManager;

    public CommsService(
            NoticeRepository notices,
            NoticeTargetRepository targets,
            NoticeFileRepository noticeFiles,
            NotificationDeliveryRepository deliveries,
            SchoolMenuRepository menus,
            MailboxRepository mailbox,
            SectionRepository sections,
            RoleRepository roles,
            UserAccountRepository users,
            EmployeeRepository employees,
            AdmissionService admissionService,
            FileStore files,
            AuditService auditService,
            SchoolAccess access,
            EntityManager entityManager) {
        this.notices = notices;
        this.targets = targets;
        this.noticeFiles = noticeFiles;
        this.deliveries = deliveries;
        this.menus = menus;
        this.mailbox = mailbox;
        this.sections = sections;
        this.roles = roles;
        this.users = users;
        this.employees = employees;
        this.admissionService = admissionService;
        this.files = files;
        this.auditService = auditService;
        this.access = access;
        this.entityManager = entityManager;
    }

    @Transactional
    public NoticeResponse publish(NoticeRequest request) {
        School school = access.requireSchool();
        String audience = request.audienceType().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("SCHOOL", "SECTION", "ROLE", "USERS").contains(audience)) {
            throw ApiException.badRequest("Audience must be SCHOOL, SECTION, ROLE, or USERS");
        }
        UserAccount actor = users.findById(access.actor().getId()).orElseThrow();
        Notice notice = new Notice();
        notice.setSchool(school);
        notice.setTitle(request.title().trim());
        notice.setBody(request.body().trim());
        notice.setAudienceType(audience);
        notice.setCreatedBy(actor);
        notices.save(notice);
        if ("SECTION".equals(audience)) {
            Section section = sections.findById(request.sectionId() == null ? -1 : request.sectionId())
                    .filter(item -> item.getSchoolClass().getSchool().getId().equals(school.getId()))
                    .orElseThrow(() -> ApiException.notFound("Section not found"));
            NoticeTarget target = new NoticeTarget();
            target.setNotice(notice);
            target.setSection(section);
            targets.save(target);
        } else if ("ROLE".equals(audience)) {
            Role role = roles.findByCode(request.roleCode() == null ? "" : request.roleCode().trim().toUpperCase(Locale.ROOT))
                    .orElseThrow(() -> ApiException.badRequest("Unknown role"));
            NoticeTarget target = new NoticeTarget();
            target.setNotice(notice);
            target.setRole(role);
            targets.save(target);
        } else if ("USERS".equals(audience)) {
            if (request.userIds() == null || request.userIds().isEmpty()) {
                throw ApiException.badRequest("Choose at least one person");
            }
            for (Long userId : request.userIds()) {
                UserAccount user = users.findById(userId)
                        .filter(item -> item.getSchool() != null && item.getSchool().getId().equals(school.getId()))
                        .orElseThrow(() -> ApiException.notFound("User not found"));
                NoticeTarget target = new NoticeTarget();
                target.setNotice(notice);
                target.setUser(user);
                targets.save(target);
            }
        }
        for (Long userId : recipients(notice)) {
            NotificationDelivery delivery = new NotificationDelivery();
            delivery.setNotice(notice);
            delivery.setUser(users.findById(userId).orElseThrow());
            delivery.setChannel("IN_APP");
            delivery.setStatus("UNREAD");
            deliveries.save(delivery);
        }
        auditService.record(school.getId(), actor.getId(), "CREATE", "notice", notice.getId());
        return noticeResponse(notice);
    }

    @Transactional
    public void addNoticeFile(Long noticeId, MultipartFile file) {
        School school = access.requireSchool();
        Notice notice = requireNotice(noticeId, school.getId());
        String key = files.save(file);
        NoticeFile row = new NoticeFile();
        row.setNotice(notice);
        row.setFileKey(key);
        row.setFileName(file.getOriginalFilename() == null ? "file" : file.getOriginalFilename());
        noticeFiles.save(row);
    }

    @Transactional(readOnly = true)
    public List<NoticeResponse> listNotices(Long studentId) {
        if (access.has("notices.publish") && studentId == null) {
            return notices.findBySchoolIdOrderByCreatedAtDesc(access.requireSchool().getId()).stream().map(this::noticeResponse).toList();
        }
        Student student = admissionService.requireOwnChild(studentId);
        Set<Long> household = household(student);
        Enrollment enrollment = activeEnrollment(student.getId());
        return notices.findBySchoolIdOrderByCreatedAtDesc(student.getSchool().getId()).stream()
                .filter(notice -> visibleToChild(notice, enrollment, household))
                .map(this::noticeResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public Resource noticeFile(Long noticeId, Long fileId, Long studentId) {
        Notice notice = notices.findById(noticeId).orElseThrow(() -> ApiException.notFound("Notice not found"));
        if (access.has("notices.publish")) {
            if (!notice.getSchool().getId().equals(access.requireSchool().getId())) {
                throw ApiException.notFound("Notice not found");
            }
        } else {
            Student student = admissionService.requireOwnChild(studentId);
            if (!visibleToChild(notice, activeEnrollment(student.getId()), household(student))) {
                throw ApiException.notFound("Notice not found");
            }
        }
        NoticeFile file = noticeFiles.findById(fileId)
                .filter(item -> item.getNotice().getId().equals(notice.getId()))
                .orElseThrow(() -> ApiException.notFound("File not found"));
        return files.load(file.getFileKey());
    }

    @Transactional
    public MenuResponse createMenu(MenuRequest request) {
        School school = access.requireSchool();
        String group = request.group().trim().toUpperCase(Locale.ROOT);
        if (!Set.of("MENU", "SUB_MENU").contains(group)) {
            throw ApiException.badRequest("Group must be MENU or SUB_MENU");
        }
        SchoolMenuItem item = new SchoolMenuItem();
        item.setSchool(school);
        item.setMenuGroup(group);
        item.setTitle(request.title().trim());
        item.setSortOrder(request.sortOrder());
        item.setBody(request.body());
        menus.save(item);
        auditService.record(school.getId(), access.actor().getId(), "CREATE", "school_menu", item.getId());
        return menuResponse(item);
    }

    @Transactional(readOnly = true)
    public List<MenuResponse> listMenus() {
        return menus.findBySchoolIdOrderBySortOrderAsc(access.requireSchool().getId()).stream().map(this::menuResponse).toList();
    }

    @Transactional
    public MessageResponse send(MessageRequest request) {
        Student student = admissionService.requireOwnChild(request.studentId());
        if (request.teacherEmployeeId() == null) {
            throw ApiException.badRequest("Choose a teacher");
        }
        Employee teacher = requireTeacherOfChild(student, request.teacherEmployeeId());
        UserAccount sender = users.findById(access.actor().getId()).orElseThrow();
        UserAccount teacherUser = teacher.getUser();
        if (request.draft()) {
            MailboxMessage draft = copy(student, sender, sender, "DRAFT", request.subject(), request.body(), null);
            return messageResponse(draft);
        }
        OffsetDateTime sentAt = OffsetDateTime.now();
        MailboxMessage sent = copy(student, sender, sender, "SENT", request.subject(), request.body(), sentAt);
        for (UserAccount recipient : householdUsers(student)) {
            if (!recipient.getId().equals(sender.getId())) {
                copy(student, recipient, sender, "INBOX", request.subject(), request.body(), sentAt);
            }
        }
        if (teacherUser != null && !teacherUser.getId().equals(sender.getId())) {
            copy(student, teacherUser, sender, "INBOX", request.subject(), request.body(), sentAt);
        }
        auditService.record(student.getSchool().getId(), sender.getId(), "CREATE", "message", sent.getId());
        return messageResponse(sent);
    }

    @Transactional
    public MessageResponse reply(Long messageId, String body) {
        MailboxMessage original = mailbox.findById(messageId)
                .filter(item -> item.getOwner().getId().equals(access.actor().getId()))
                .orElseThrow(() -> ApiException.notFound("Message not found"));
        Student student = original.getStudent();
        UserAccount sender = original.getOwner();
        Employee teacher = employees.findByUserId(sender.getId()).orElse(null);
        OffsetDateTime sentAt = OffsetDateTime.now();
        String subject = original.getSubject().startsWith("Re:") ? original.getSubject() : "Re: " + original.getSubject();
        MailboxMessage sent = copy(student, sender, sender, "SENT", subject, body, sentAt);
        if (teacher != null) {
            for (UserAccount recipient : householdUsers(student)) {
                copy(student, recipient, sender, "INBOX", subject, body, sentAt);
            }
        } else {
            throw ApiException.badRequest("Reply from the teacher inbox");
        }
        return messageResponse(sent);
    }

    @Transactional(readOnly = true)
    public List<MessageResponse> listMessages(Long studentId, String folder) {
        String box = folder == null ? "INBOX" : folder.trim().toUpperCase(Locale.ROOT);
        Long childId = studentId;
        if (!access.hasRole("TEACHER") || access.hasRole("PARENT") || access.hasRole("STUDENT")) {
            childId = admissionService.requireOwnChild(studentId).getId();
        } else if (childId == null) {
            throw ApiException.badRequest("Choose a student");
        } else {
            admissionService.requireVisibleStudent(childId);
        }
        return mailbox.findByOwnerIdAndStudentIdAndFolderOrderByCreatedAtDesc(access.actor().getId(), childId, box).stream()
                .filter(item -> !"DRAFT".equals(item.getFolder()) || item.getSender().getId().equals(access.actor().getId()))
                .map(this::messageResponse)
                .toList();
    }

    @Transactional
    public void trash(Long messageId) {
        MailboxMessage message = mailbox.findById(messageId)
                .filter(item -> item.getOwner().getId().equals(access.actor().getId()))
                .orElseThrow(() -> ApiException.notFound("Message not found"));
        message.setFolder("TRASH");
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> myNotifications() {
        Long userId = access.actor().getId();
        return deliveries.findByUser_IdOrderByIdDesc(userId).stream()
                .limit(30)
                .map(this::notificationResponse)
                .toList();
    }

    @Transactional
    public void markNotificationRead(Long deliveryId) {
        Long userId = access.actor().getId();
        NotificationDelivery delivery = deliveries.findById(deliveryId)
                .filter(item -> item.getUser().getId().equals(userId))
                .orElseThrow(() -> ApiException.notFound("Notification not found"));
        delivery.setStatus("READ");
        deliveries.save(delivery);
    }

    @Transactional
    public void markAllNotificationsRead() {
        Long userId = access.actor().getId();
        for (NotificationDelivery delivery : deliveries.findByUser_IdAndStatus(userId, "UNREAD")) {
            delivery.setStatus("READ");
            deliveries.save(delivery);
        }
    }

    private NotificationResponse notificationResponse(NotificationDelivery delivery) {
        Notice notice = delivery.getNotice();
        return new NotificationResponse(
                delivery.getId(),
                notice.getId(),
                notice.getTitle(),
                notice.getBody(),
                delivery.getStatus(),
                notice.getCreatedAt());
    }

    private boolean visibleToChild(Notice notice, Enrollment enrollment, Set<Long> household) {
        if (!notice.getSchool().getId().equals(enrollment.getStudent().getSchool().getId())) {
            return false;
        }
        if ("SCHOOL".equals(notice.getAudienceType())) {
            return true;
        }
        List<NoticeTarget> rows = targets.findByNoticeId(notice.getId());
        if ("SECTION".equals(notice.getAudienceType())) {
            return rows.stream().anyMatch(target -> target.getSection() != null && target.getSection().getId().equals(enrollment.getSection().getId()));
        }
        if ("ROLE".equals(notice.getAudienceType())) {
            return rows.stream().anyMatch(target -> target.getRole() != null && ("STUDENT".equals(target.getRole().getCode()) || "PARENT".equals(target.getRole().getCode())));
        }
        return rows.stream().anyMatch(target -> target.getUser() != null && household.contains(target.getUser().getId()));
    }

    private Set<Long> recipients(Notice notice) {
        Set<Long> ids = new HashSet<>();
        if ("SCHOOL".equals(notice.getAudienceType())) {
            ids.addAll(entityManager.createQuery("select u.id from UserAccount u where u.school.id = :schoolId", Long.class)
                    .setParameter("schoolId", notice.getSchool().getId()).getResultList());
            return ids;
        }
        for (NoticeTarget target : targets.findByNoticeId(notice.getId())) {
            if (target.getUser() != null) {
                ids.add(target.getUser().getId());
            }
            if (target.getRole() != null) {
                ids.addAll(entityManager.createQuery("""
                                select ur.user.id from UserRole ur
                                where ur.role.id = :roleId and ur.school.id = :schoolId
                                """, Long.class)
                        .setParameter("roleId", target.getRole().getId())
                        .setParameter("schoolId", notice.getSchool().getId())
                        .getResultList());
            }
            if (target.getSection() != null) {
                ids.addAll(entityManager.createQuery("""
                                select e.student.user.id from Enrollment e
                                where e.section.id = :sectionId and e.status = 'ACTIVE' and e.student.user is not null
                                """, Long.class)
                        .setParameter("sectionId", target.getSection().getId())
                        .getResultList());
                ids.addAll(entityManager.createQuery("""
                                select link.parent.user.id from StudentParent link
                                where link.student.id in (
                                    select e.student.id from Enrollment e
                                    where e.section.id = :sectionId and e.status = 'ACTIVE'
                                )
                                """, Long.class)
                        .setParameter("sectionId", target.getSection().getId())
                        .getResultList());
            }
        }
        return ids;
    }

    private Employee requireTeacherOfChild(Student student, Long employeeId) {
        Enrollment enrollment = activeEnrollment(student.getId());
        Long count = entityManager.createQuery("""
                        select count(o) from Offering o
                        where o.teacher.id = :teacherId
                          and o.section.id = :sectionId
                          and o.academicYear.id = :yearId
                        """, Long.class)
                .setParameter("teacherId", employeeId)
                .setParameter("sectionId", enrollment.getSection().getId())
                .setParameter("yearId", enrollment.getAcademicYear().getId())
                .getSingleResult();
        if (count == 0) {
            throw ApiException.notFound("Employee not found");
        }
        return employees.findById(employeeId).orElseThrow(() -> ApiException.notFound("Employee not found"));
    }

    private Set<Long> household(Student student) {
        Set<Long> ids = new HashSet<>();
        if (student.getUser() != null) {
            ids.add(student.getUser().getId());
        }
        householdUsers(student).forEach(user -> ids.add(user.getId()));
        return ids;
    }

    private List<UserAccount> householdUsers(Student student) {
        List<UserAccount> usersInHouse = new ArrayList<>();
        if (student.getUser() != null) {
            usersInHouse.add(student.getUser());
        }
        usersInHouse.addAll(entityManager.createQuery("""
                        select link.parent.user from StudentParent link
                        where link.student.id = :studentId
                        """, UserAccount.class)
                .setParameter("studentId", student.getId())
                .getResultList());
        return usersInHouse;
    }

    private Enrollment activeEnrollment(Long studentId) {
        return entityManager.createQuery("select e from Enrollment e where e.student.id = :id and e.status = 'ACTIVE'", Enrollment.class)
                .setParameter("id", studentId)
                .getResultStream()
                .findFirst()
                .orElseThrow(() -> ApiException.badRequest("The student has no active enrollment"));
    }

    @Transactional
    public void notifyLinkedParents(Student student, String subject, String body) {
        UserAccount sender = users.findById(access.actor().getId()).orElseThrow(() -> ApiException.notFound("User not found"));
        List<UserAccount> parents = entityManager.createQuery("""
                        select sp.parent.user from StudentParent sp
                        where sp.student.id = :studentId and sp.parent.user is not null
                        """, UserAccount.class)
                .setParameter("studentId", student.getId())
                .getResultList();
        OffsetDateTime now = OffsetDateTime.now();
        for (UserAccount parent : parents) {
            mailbox.save(copy(student, parent, sender, "INBOX", subject, body, now));
        }
    }

    private MailboxMessage copy(Student student, UserAccount owner, UserAccount sender, String folder, String subject, String body, OffsetDateTime sentAt) {
        MailboxMessage message = new MailboxMessage();
        message.setSchool(student.getSchool());
        message.setStudent(student);
        message.setOwner(owner);
        message.setSender(sender);
        message.setFolder(folder);
        message.setSubject(subject.trim());
        message.setBody(body.trim());
        message.setSentAt(sentAt);
        return mailbox.save(message);
    }

    private Notice requireNotice(Long id, Long schoolId) {
        return notices.findById(id).filter(notice -> notice.getSchool().getId().equals(schoolId))
                .orElseThrow(() -> ApiException.notFound("Notice not found"));
    }

    private NoticeResponse noticeResponse(Notice notice) {
        return new NoticeResponse(notice.getId(), notice.getTitle(), notice.getBody(), notice.getAudienceType(), notice.getCreatedAt(), !noticeFiles.findByNoticeId(notice.getId()).isEmpty());
    }

    private MenuResponse menuResponse(SchoolMenuItem item) {
        return new MenuResponse(item.getId(), item.getMenuGroup(), item.getTitle(), item.getSortOrder(), item.getBody(), item.getFileKey() != null);
    }

    private MessageResponse messageResponse(MailboxMessage message) {
        String senderName = message.getSender().getEmail() == null ? "User" : message.getSender().getEmail();
        return new MessageResponse(message.getId(), message.getStudent().getId(), message.getFolder(), message.getSubject(), message.getBody(), senderName, message.getSentAt());
    }
}
