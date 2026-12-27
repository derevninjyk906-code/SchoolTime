# SchoolTime

SchoolTime is a simple, offline-first Android timetable. It shows today's lessons, tomorrow's lessons and the full Monday–Friday school week.

## Features

- Fixed weekly timetable: Monday to Friday.
- Lesson number, subject, start time, end time, room and teacher.
- Today and tomorrow views.
- Full weekly timetable and home-screen widget.
- Import a JSON timetable generated from a photo or screenshot with your own AI assistant.
- Local storage; no school portal or account is required.
- Dark graphite interface with indigo accents.

## Import a timetable

1. Open the **AI instructions** in the app and copy them.
2. Send the instructions and a clear photo/screenshot of your timetable to your AI assistant.
3. Check that the generated subjects and times match the original.
4. Save the returned JSON as `SchoolTimeSchedule.json`.
5. In SchoolTime, choose **Load schedule file** and select the JSON.

The app does not connect to EPOS or any school portal. AI processing is not built into the app yet; you can use a separate local model and import its JSON output.

## JSON format (schema 1.0)

```json
{
  "schema_version": "1.0",
  "school_name": "My School",
  "notes": [],
  "days": {
    "monday": {
      "slots": [
        {
          "label": "1",
          "subject": "Mathematics",
          "start_time": "08:30",
          "end_time": "09:15",
          "room": "204",
          "teacher": "Optional"
        }
      ]
    },
    "tuesday": { "slots": [] },
    "wednesday": { "slots": [] },
    "thursday": { "slots": [] },
    "friday": { "slots": [] }
  }
}
```

- Day names are lowercase: `monday` through `friday`.
- Every lesson needs `label`, `subject`, `start_time` and `end_time`.
- Time format is 24-hour `HH:mm`.
- Lessons are displayed in start-time order.
- Use an empty `slots` array for a day with no lessons.
- There is deliberately no cycle, rotating week, A/B week or date-based override.

## Build

Open the project in Android Studio and run the `app` configuration, or use:

```bash
./gradlew testDebugUnitTest assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/`.

## Upstream

SchoolTime is based on the Roto Android project. See [the upstream repository](https://github.com/AnicetusCer/roto) and [the licence](LICENSE) for attribution and licence terms.
