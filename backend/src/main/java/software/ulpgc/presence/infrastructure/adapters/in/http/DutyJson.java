package software.ulpgc.presence.infrastructure.adapters.in.http;

import software.ulpgc.presence.architecture.domain.schedule.OnCallDuty;
import software.ulpgc.presence.architecture.domain.schedule.OnCallMode;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

record DutyJson(String start, Integer durationMinutes, String mode) {
    static List<DutyJson> fromAll(List<OnCallDuty> duties) {
        List<DutyJson> result = new ArrayList<>();
        for (OnCallDuty duty : duties) result.add(from(duty));
        return result;
    }

    static List<OnCallDuty> toDomain(List<DutyJson> duties) {
        List<OnCallDuty> result = new ArrayList<>();
        for (DutyJson duty : duties) result.add(duty.toDomain());
        return result;
    }

    private static DutyJson from(OnCallDuty duty) {
        return new DutyJson(duty.start().toString(), (int) duty.duration().toMinutes(), duty.mode().name());
    }

    private OnCallDuty toDomain() {
        return new OnCallDuty(Fields.dateTime(start, "start"),
                Duration.ofMinutes(Fields.required(durationMinutes, "durationMinutes")),
                Fields.option(OnCallMode.class, mode, "mode"));
    }
}
