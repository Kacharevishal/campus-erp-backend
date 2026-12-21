package com.campus.erp.comms;

import com.campus.erp.comms.CommsDtos.MenuRequest;
import com.campus.erp.comms.CommsDtos.MenuResponse;
import com.campus.erp.comms.CommsDtos.MessageRequest;
import com.campus.erp.comms.CommsDtos.MessageResponse;
import com.campus.erp.comms.CommsDtos.NoticeRequest;
import com.campus.erp.comms.CommsDtos.NoticeResponse;
import com.campus.erp.comms.CommsDtos.NotificationResponse;
import com.campus.erp.comms.CommsDtos.ReplyRequest;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class CommsController {

    private final CommsService commsService;

    public CommsController(CommsService commsService) {
        this.commsService = commsService;
    }

    @PostMapping("/notices")
    @PreAuthorize("hasAuthority('notices.publish')")
    public NoticeResponse publish(@Valid @RequestBody NoticeRequest request) {
        return commsService.publish(request);
    }

    @PostMapping("/notices/{id}/files")
    @PreAuthorize("hasAuthority('notices.publish')")
    public ResponseEntity<Void> addFile(@PathVariable Long id, @RequestParam MultipartFile file) {
        commsService.addNoticeFile(id, file);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/notices")
    @PreAuthorize("hasAnyAuthority('notices.publish','attendance.read')")
    public List<NoticeResponse> notices(@RequestParam(required = false) Long studentId) {
        return commsService.listNotices(studentId);
    }

    @GetMapping("/notices/{id}/files/{fileId}")
    @PreAuthorize("hasAnyAuthority('notices.publish','attendance.read')")
    public ResponseEntity<Resource> noticeFile(@PathVariable Long id, @PathVariable Long fileId, @RequestParam(required = false) Long studentId) {
        return ResponseEntity.ok(commsService.noticeFile(id, fileId, studentId));
    }

    @PostMapping("/school-menus")
    @PreAuthorize("hasAuthority('notices.publish')")
    public MenuResponse createMenu(@Valid @RequestBody MenuRequest request) {
        return commsService.createMenu(request);
    }

    @GetMapping("/school-menus")
    @PreAuthorize("hasAnyAuthority('notices.publish','attendance.read')")
    public List<MenuResponse> menus() {
        return commsService.listMenus();
    }

    @PostMapping("/messages")
    @PreAuthorize("hasAuthority('messages.send')")
    public MessageResponse send(@Valid @RequestBody MessageRequest request) {
        return commsService.send(request);
    }

    @PostMapping("/messages/{id}/reply")
    @PreAuthorize("hasAuthority('messages.send')")
    public MessageResponse reply(@PathVariable Long id, @Valid @RequestBody ReplyRequest request) {
        return commsService.reply(id, request.body());
    }

    @GetMapping("/messages")
    @PreAuthorize("hasAuthority('messages.send')")
    public List<MessageResponse> messages(@RequestParam(required = false) Long studentId, @RequestParam(required = false) String folder) {
        return commsService.listMessages(studentId, folder);
    }

    @PostMapping("/messages/{id}/trash")
    @PreAuthorize("hasAuthority('messages.send')")
    public ResponseEntity<Void> trash(@PathVariable Long id) {
        commsService.trash(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me/notifications")
    @PreAuthorize("isAuthenticated()")
    public List<NotificationResponse> myNotifications() {
        return commsService.myNotifications();
    }

    @PostMapping("/me/notifications/{id}/read")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> markNotificationRead(@PathVariable Long id) {
        commsService.markNotificationRead(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/me/notifications/read-all")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> markAllNotificationsRead() {
        commsService.markAllNotificationsRead();
        return ResponseEntity.noContent().build();
    }
}
