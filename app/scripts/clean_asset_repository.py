import re

with open('/app/applet/app/src/main/java/com/example/data/repository/AssetRepository.kt', 'r') as f:
    content = f.read()

# Remove getQiblaConfig()
content = re.sub(r'    fun getQiblaConfig\(\).*?(?=\n    fun getPrayerTimesForMonth)', '', content, flags=re.DOTALL)

# Remove getPrayerTimesForMonth()
content = re.sub(r'    fun getPrayerTimesForMonth\(\w+: Int\): List<DayPrayerTimes> \{.*?(?=\n    fun getTakvimiDaysForMonth)', '', content, flags=re.DOTALL)

# Remove getTakvimiDaysForMonth()
content = re.sub(r'    fun getTakvimiDaysForMonth\(\w+: Int\): List<TakvimiDayData> \{.*?(?=\n    fun getEventsForYear)', '', content, flags=re.DOTALL)

# Remove getPrayerTimesForMonthPath()
content = re.sub(r'    fun getPrayerTimesForMonthPath\(\w+: Int, \w+: String\): List<DayPrayerTimes> \{.*?(?=\n    fun getTakvimiDaysForMonthPath)', '', content, flags=re.DOTALL)

# Remove getTakvimiDaysForMonthPath()
content = re.sub(r'    fun getTakvimiDaysForMonthPath\(\w+: Int, \w+: String\): List<TakvimiDayData> \{.*?(?=\n    fun getQiblaConfigPath)', '', content, flags=re.DOTALL)

# Remove getQiblaConfigPath()
content = re.sub(r'    fun getQiblaConfigPath\(\w+: String\): QiblaConfig \{.*?(?=\n\})', '', content, flags=re.DOTALL)

with open('/app/applet/app/src/main/java/com/example/data/repository/AssetRepository.kt', 'w') as f:
    f.write(content)
