import re

with open('/app/applet/app/src/test/java/com/example/engine/SerbiaRegionalPrayerProfileTest.kt', 'r') as f:
    content = f.read()

old_loop = r"""        for \(month in 1\.\.12\) \{
            val monthFile = File\(baseDir, String\.format\("prayers_2026_%02d\.json", month\)\)
            assertTrue\("Month \$month file must exist", monthFile\.exists\(\)\)
            val monthText = monthFile\.readText\(\)
            assertTrue\("Month file must contain month \$month", monthText\.contains\("\"month\": \$month"\)\)
            assertTrue\("Month file must contain year 2026", monthText\.contains\("\"year\": 2026"\)\)
            assertTrue\("Month file must contain fajr entries", monthText\.contains\("\"fajr\":"\)\)
            assertTrue\("Month file must contain maghrib entries", monthText\.contains\("\"maghrib\":"\)\)
        \}"""

new_block = """        val prayersFile = File(baseDir, "prayers_2026.json")
        assertTrue("Prayers file must exist", prayersFile.exists())
        val prayersText = prayersFile.readText()
        assertTrue("Prayers file must contain fajr entries", prayersText.contains("\\"fajr\\":"))
        assertTrue("Prayers file must contain maghrib entries", prayersText.contains("\\"maghrib\\":"))"""

content = re.sub(old_loop, new_block, content, flags=re.MULTILINE)

with open('/app/applet/app/src/test/java/com/example/engine/SerbiaRegionalPrayerProfileTest.kt', 'w') as f:
    f.write(content)
