/** Everything the web applications need from the backend. Each adapter decides how to get it. */
export class PresenceApi {
    people() { throw new Error("Not implemented"); }
    presence(personId) { throw new Error("Not implemented"); }
    clock(personId, type) { throw new Error("Not implemented"); }
    clockEvents(personId, from, to) { throw new Error("Not implemented"); }
    attendance(personId, from, to) { throw new Error("Not implemented"); }
    schedules() { throw new Error("Not implemented"); }
    addSchedule(schedule) { throw new Error("Not implemented"); }
    assignments() { throw new Error("Not implemented"); }
    assign(assignment) { throw new Error("Not implemented"); }
    holidays() { throw new Error("Not implemented"); }
    addHoliday(holiday) { throw new Error("Not implemented"); }
    exceptions() { throw new Error("Not implemented"); }
    addException(exception) { throw new Error("Not implemented"); }
}

/** An error with a stable code, so that each page can show its own text. */
export class ApiError extends Error {
    constructor(code) {
        super(code);
        this.code = code;
    }
}
