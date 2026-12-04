package chat.liuxin.missionbook.sync;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.regex.Pattern;

/** v1 的完整计划任务快照，字段与本地 SQLite 表独立演进。 */
public record MissionSyncTask(String title, String description, String location, String why,
                              String verificationPolicy, String scheduledDate, String timeZone,
                              int plannedDurationMinutes, String objective, List<String> steps,
                              String verificationCriteria, String notes, Long createdAt, Long cancelledAt) {
    private static final Pattern DATE = Pattern.compile("[0-9]{4}-[0-9]{2}-[0-9]{2}");
    private static final Pattern WHITESPACE = Pattern.compile("\\s+", Pattern.UNICODE_CHARACTER_CLASS);
    private static final long MAX_TIMESTAMP = 253402300799999L;

    boolean valid() {
        return nonBlank(title, 2000) && optional(description, 20000) && optional(why, 20000)
                && (location == null || nonBlank(location, 200)
                    && WHITESPACE.matcher(location.strip()).replaceAll(" ").equals(location))
                && ("SELF_REPORT".equals(verificationPolicy) || "OPTIONAL_EVIDENCE".equals(verificationPolicy))
                && validSchedule() && nonBlank(objective, 20000) && steps != null && steps.size() <= 100
                && steps.stream().allMatch(step -> nonBlank(step, 2000) && step.equals(step.strip()))
                && optional(verificationCriteria, 20000)
                && (notes == null || nonBlank(notes, 20000) && notes.equals(notes.strip()))
                && validTimestamp(createdAt) && (cancelledAt == null || validTimestamp(cancelledAt));
    }

    private boolean validSchedule() {
        if (scheduledDate == null || !DATE.matcher(scheduledDate).matches() || !nonBlank(timeZone, 128)
                || plannedDurationMinutes < 1 || plannedDurationMinutes > 1440) {
            return false;
        }
        try {
            LocalDate.parse(scheduledDate);
            return ZoneId.getAvailableZoneIds().contains(timeZone) || "UTC".equals(timeZone);
        } catch (DateTimeException e) {
            return false;
        }
    }

    private static boolean nonBlank(String text, int max) {
        return text != null && !text.isBlank() && optional(text, max);
    }

    private static boolean optional(String text, int max) {
        return text == null || text.indexOf('\0') < 0 && text.codePointCount(0, text.length()) <= max;
    }

    private static boolean validTimestamp(Long value) {
        return value != null && value >= 0 && value <= MAX_TIMESTAMP;
    }
}
