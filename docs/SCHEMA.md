# SchoolTime JSON schema 1.0

SchoolTime imports a fixed Monday–Friday timetable. It does not support rotating weeks, cycle anchors, date overrides or A/B week patterns.

## Required structure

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
          "teacher": "Ms Smith"
        }
      ],
      "notes": []
    },
    "tuesday": { "slots": [] },
    "wednesday": { "slots": [] },
    "thursday": { "slots": [] },
    "friday": { "slots": [] }
  }
}
```

## Fields

- `schema_version`: must be `"1.0"`.
- `school_name`: name displayed in the app.
- `notes`: optional general notes.
- `days`: weekday map. Use lowercase day names from Monday to Friday.
- `slots`: lessons in the order they happen.
- `label`: lesson number, usually `"1"`, `"2"`, etc.
- `subject`: lesson subject.
- `start_time`, `end_time`: required 24-hour times in `HH:mm` format.
- `room`, `teacher`: optional details.

A day with no lessons should have `"slots": []`. Do not repeat or rotate a week template: Monday always means Monday, Tuesday always means Tuesday, and so on. The timetable is resolved by weekday, not by calendar date.
