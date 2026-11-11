package ru.skillbox.eventify.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "notification_preferences")
@Getter
@Setter
@NoArgsConstructor
public class NotificationPreferences {

    /** PK одновременно является FK на users — так моделирована связь 1:1 в БД */
    @Id
    @Column(name = "user_id")
    private Long userId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "notify_new_events", nullable = false)
    private Boolean notifyNewEvents = true;

    @Column(name = "notify_upcoming", nullable = false)
    private Boolean notifyUpcoming = true;

    @Column(name = "notify_before_hours", nullable = false)
    private Integer notifyBeforeHours = 24;
}

