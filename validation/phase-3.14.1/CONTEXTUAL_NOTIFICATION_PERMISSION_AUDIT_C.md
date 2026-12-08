# Contextual Notification Permission — Decision C — Phase 3.14.1

## Scope
Investigate notification permission flow.

## Findings
- `NotificationPreferencesScreen` requests `POST_NOTIFICATIONS` when a reminder is enabled.
- Permission is requested contextually, not during Qibla setup.
- Denial handling and rescheduling logic exist.
- Notification scheduling is tied to prayer times.

## Conclusion
Notification permission is already requested contextually. No change is required. The flow should be preserved.