package com.hireflow.service.impl;

import com.hireflow.domain.Notification;
import com.hireflow.domain.NotificationType;
import com.hireflow.dto.CommonDtos.PageResponse;
import com.hireflow.dto.NotificationDtos.NotificationResponse;
import com.hireflow.exception.NotFoundException;
import com.hireflow.mapper.DtoMapper;
import com.hireflow.repository.NotificationRepository;
import com.hireflow.repository.UserRepository;
import com.hireflow.service.NotificationService;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final DtoMapper mapper;
    private final Clock clock;

    @Override
    @Transactional
    public void notifyUser(Long userId, NotificationType type, String title, String message, String link,
                           String referenceType, Long referenceId, String dedupeKey) {
        if (userId == null) {
            return;
        }
        if (dedupeKey != null && notificationRepository.existsByUserIdAndDedupeKey(userId, dedupeKey)) {
            return;
        }
        Notification n = new Notification();
        n.setUser(userRepository.getReferenceById(userId));
        n.setType(type);
        n.setTitle(truncate(title, 160));
        n.setMessage(truncate(message, 500));
        n.setLink(link);
        n.setReferenceType(referenceType);
        n.setReferenceId(referenceId);
        n.setDedupeKey(dedupeKey);
        n.setCreatedAt(clock.instant());
        notificationRepository.save(n);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<NotificationResponse> list(Long userId, boolean unreadOnly, Pageable pageable) {
        Page<Notification> page = unreadOnly
                ? notificationRepository.findByUserIdAndReadFlagFalse(userId, pageable)
                : notificationRepository.findByUserId(userId, pageable);
        return PageResponse.of(page.map(mapper::notification));
    }

    @Override
    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFlagFalse(userId);
    }

    @Override
    @Transactional
    public void markRead(Long userId, Long notificationId) {
        Notification n = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> new NotFoundException("Notification not found"));
        if (!n.isReadFlag()) {
            n.setReadFlag(true);
            n.setReadAt(clock.instant());
        }
    }

    @Override
    @Transactional
    public int markAllRead(Long userId) {
        return notificationRepository.markAllRead(userId, clock.instant());
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
