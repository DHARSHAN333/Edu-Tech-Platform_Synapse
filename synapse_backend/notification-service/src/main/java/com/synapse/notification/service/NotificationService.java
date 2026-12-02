package com.synapse.notification.service;

import com.synapse.notification.dto.request.CourseCompletionNotificationRequest;
import com.synapse.notification.dto.request.DispatchNotificationRequest;
import com.synapse.notification.dto.request.UpdatePreferenceRequest;
import com.synapse.notification.dto.response.NotificationResponse;
import com.synapse.notification.dto.response.PreferenceResponse;

import java.util.List;
import java.util.UUID;

public interface NotificationService {

    NotificationResponse dispatch(DispatchNotificationRequest request);

    NotificationResponse notifyCourseCompletion(CourseCompletionNotificationRequest request);

    List<NotificationResponse> getNotifications(UUID userId);

    NotificationResponse markAsRead(UUID notificationId, UUID userId);

    List<PreferenceResponse> updatePreferences(UUID userId, UpdatePreferenceRequest request);

    List<PreferenceResponse> getPreferences(UUID userId);

    long getUnreadCount(UUID userId);

    void deleteNotification(UUID notificationId, UUID userId);
}
