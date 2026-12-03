# Location, Qibla and Permission Flow — Phase 3.14

## Scope
GPS, sensors, and Qibla setup.

## Findings
- Location onboarding uses `OnboardingViewModel` and `LocationRepository`.
- Qibla uses `QiblaEngine` and `CompassEngine`.
- Sensor handling includes rotation vector and fallback.
- Permission handling uses Accompanist.

## Conclusion
The flow is grounded in actual implementation. Manual fallback and sensor readiness are supported. No permissions were modified.