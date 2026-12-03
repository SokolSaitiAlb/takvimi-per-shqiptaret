# Android Sensor Compass Report — Independent Engine

## Scope
Document sensor compass implementation.

## Findings
- CompassEngine uses TYPE_ROTATION_VECTOR with fallback to accelerometer + magnetometer.
- QiblaCompassView uses rotation vector or geomagnetic rotation vector with display remapping.
- Sensor listeners are registered on resume and unregistered on pause.
- Sensor accuracy is reported.

## Conclusion
Real sensor-based compass is implemented with lifecycle management. Physical device validation is required.