package com.moneymate.notification.service;

import com.moneymate.common.exception.ApiException;
import com.moneymate.notification.dto.NotificationResponse;
import com.moneymate.notification.entity.Notification;
import com.moneymate.notification.repository.NotificationRepository;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private static final int LIST_LIMIT = 50;

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    /** Other modules call this to tell the user something. Runs in the caller's transaction. */
    @Transactional
    public void create(Long userId, String type, String title, String message, Long refId) {
        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setRefId(refId);
        notificationRepository.save(n);
    }

    @Transactional(readOnly = true)
    public boolean alreadySent(Long userId, String type, Long refId) {
        return notificationRepository.existsByUserIdAndTypeAndRefId(userId, type, refId);
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> list(Long userId, boolean unreadOnly) {
        PageRequest page = PageRequest.of(0, LIST_LIMIT);
        List<Notification> items = unreadOnly
                ? notificationRepository.findByUserIdAndReadFalseOrderByCreatedAtDescIdDesc(userId, page)
                : notificationRepository.findByUserIdOrderByCreatedAtDescIdDesc(userId, page);
        return items.stream().map(NotificationResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public void markRead(Long userId, Long id) {
        Notification n = notificationRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> ApiException.notFound("NOTIFICATION_NOT_FOUND", "Notification not found."));
        n.setRead(true);
    }

    @Transactional
    public void markAllRead(Long userId) {
        notificationRepository.markAllRead(userId);
    }
}
