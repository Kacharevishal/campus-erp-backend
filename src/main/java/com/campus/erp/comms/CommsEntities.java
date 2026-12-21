package com.campus.erp.comms;

import com.campus.erp.academic.Section;
import com.campus.erp.identity.Role;
import com.campus.erp.identity.UserAccount;
import com.campus.erp.school.School;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

@Entity
@Table(name = "notices")
class Notice {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "school_id") private School school;
    @Column(nullable = false) private String title;
    @Column(nullable = false) private String body;
    @Column(name = "audience_type", nullable = false) private String audienceType;
    @ManyToOne(optional = false) @JoinColumn(name = "created_by") private UserAccount createdBy;
    @Column(name = "created_at", nullable = false) private OffsetDateTime createdAt;
    @PrePersist void onCreate() { createdAt = OffsetDateTime.now(); }
    public Long getId() { return id; }
    public School getSchool() { return school; }
    public void setSchool(School school) { this.school = school; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public String getAudienceType() { return audienceType; }
    public void setAudienceType(String audienceType) { this.audienceType = audienceType; }
    public UserAccount getCreatedBy() { return createdBy; }
    public void setCreatedBy(UserAccount createdBy) { this.createdBy = createdBy; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}

@Entity
@Table(name = "notice_targets")
class NoticeTarget {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "notice_id") private Notice notice;
    @ManyToOne @JoinColumn(name = "section_id") private Section section;
    @ManyToOne @JoinColumn(name = "role_id") private Role role;
    @ManyToOne @JoinColumn(name = "user_id") private UserAccount user;
    public Long getId() { return id; }
    public Notice getNotice() { return notice; }
    public void setNotice(Notice notice) { this.notice = notice; }
    public Section getSection() { return section; }
    public void setSection(Section section) { this.section = section; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public UserAccount getUser() { return user; }
    public void setUser(UserAccount user) { this.user = user; }
}

@Entity
@Table(name = "notice_files")
class NoticeFile {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "notice_id") private Notice notice;
    @Column(name = "file_key", nullable = false) private String fileKey;
    @Column(name = "file_name", nullable = false) private String fileName;
    public Long getId() { return id; }
    public Notice getNotice() { return notice; }
    public void setNotice(Notice notice) { this.notice = notice; }
    public String getFileKey() { return fileKey; }
    public void setFileKey(String fileKey) { this.fileKey = fileKey; }
    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }
}

@Entity
@Table(name = "notification_deliveries")
class NotificationDelivery {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "notice_id") private Notice notice;
    @ManyToOne(optional = false) @JoinColumn(name = "user_id") private UserAccount user;
    @Column(nullable = false) private String channel;
    @Column(nullable = false) private String status;
    public Long getId() { return id; }
    public void setNotice(Notice notice) { this.notice = notice; }
    public void setUser(UserAccount user) { this.user = user; }
    public void setChannel(String channel) { this.channel = channel; }
    public void setStatus(String status) { this.status = status; }
    public String getStatus() { return status; }
    public Notice getNotice() { return notice; }
    public UserAccount getUser() { return user; }
}

@Entity
@Table(name = "school_menu_items")
class SchoolMenuItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "school_id") private School school;
    @Column(name = "menu_group", nullable = false) private String menuGroup;
    @Column(nullable = false) private String title;
    @Column(name = "sort_order", nullable = false) private int sortOrder;
    @Column(name = "file_key") private String fileKey;
    private String body;
    public Long getId() { return id; }
    public void setSchool(School school) { this.school = school; }
    public String getMenuGroup() { return menuGroup; }
    public void setMenuGroup(String menuGroup) { this.menuGroup = menuGroup; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
    public String getFileKey() { return fileKey; }
    public void setFileKey(String fileKey) { this.fileKey = fileKey; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
}

@Entity
@Table(name = "messages")
class MailboxMessage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(optional = false) @JoinColumn(name = "school_id") private School school;
    @ManyToOne(optional = false) @JoinColumn(name = "student_id") private com.campus.erp.admission.Student student;
    @ManyToOne(optional = false) @JoinColumn(name = "owner_user_id") private UserAccount owner;
    @ManyToOne(optional = false) @JoinColumn(name = "sender_user_id") private UserAccount sender;
    @Column(nullable = false) private String folder;
    @Column(nullable = false) private String subject;
    @Column(nullable = false) private String body;
    @Column(name = "sent_at") private OffsetDateTime sentAt;
    @Column(name = "created_at", nullable = false) private OffsetDateTime createdAt;
    @PrePersist void onCreate() { createdAt = OffsetDateTime.now(); }
    public Long getId() { return id; }
    public com.campus.erp.admission.Student getStudent() { return student; }
    public void setStudent(com.campus.erp.admission.Student student) { this.student = student; }
    public void setSchool(School school) { this.school = school; }
    public UserAccount getOwner() { return owner; }
    public void setOwner(UserAccount owner) { this.owner = owner; }
    public UserAccount getSender() { return sender; }
    public void setSender(UserAccount sender) { this.sender = sender; }
    public String getFolder() { return folder; }
    public void setFolder(String folder) { this.folder = folder; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }
    public OffsetDateTime getSentAt() { return sentAt; }
    public void setSentAt(OffsetDateTime sentAt) { this.sentAt = sentAt; }
}
