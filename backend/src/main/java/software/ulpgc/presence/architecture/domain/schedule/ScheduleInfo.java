package software.ulpgc.presence.architecture.domain.schedule;

/** Data shared by every kind of schedule. */
public record ScheduleInfo(String id, String name, int toleranceMinutes, boolean worksOnHolidays) {
    public ScheduleInfo {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Schedule id is required");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Schedule name is required");
        if (toleranceMinutes < 0) throw new IllegalArgumentException("Tolerance cannot be negative");
    }
}
