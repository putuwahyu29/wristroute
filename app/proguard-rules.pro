# Keep Navigation models and notification listener service intact
-keep class com.awd.wristroute.service.MapsNotificationListener { *; }

# Huawei Wear Engine: bound reflectively until the SDK dependency is
# enabled deliberately; keep SDK classes/callbacks intact for that day.
-keep class com.huawei.** { *; }
-dontwarn com.huawei.**
