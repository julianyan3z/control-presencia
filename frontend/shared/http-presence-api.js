import { ApiError, PresenceApi } from "./presence-api.js";

/** Talks to the backend with HTTP and JSON. */
export class HttpPresenceApi extends PresenceApi {
    constructor(baseUrl) {
        super();
        this.baseUrl = baseUrl;
    }

    people() { return this.get("/people"); }
    schedules() { return this.get("/schedules"); }
    assignments() { return this.get("/assignments"); }
    holidays() { return this.get("/holidays"); }
    exceptions() { return this.get("/exceptions"); }

    presence(personId) {
        return this.get(`${pathOf(personId)}/presence`);
    }

    clockEvents(personId, from, to) {
        return this.get(`${pathOf(personId)}/clock-events?from=${from}&to=${to}`);
    }

    attendance(personId, from, to) {
        return this.get(`${pathOf(personId)}/attendance?from=${from}&to=${to}`);
    }

    clock(personId, type) { return this.post("/clock-events", { personId, type }); }
    addSchedule(schedule) { return this.post("/schedules", schedule); }
    assign(assignment) { return this.post("/assignments", assignment); }
    addHoliday(holiday) { return this.post("/holidays", holiday); }
    addException(exception) { return this.post("/exceptions", exception); }

    get(path) {
        return this.send(path, {});
    }

    post(path, body) {
        const headers = { "Content-Type": "application/json" };
        return this.send(path, { method: "POST", headers, body: JSON.stringify(body) });
    }

    async send(path, options) {
        const response = await this.connect(path, options);
        const body = await response.json().catch(() => ({ code: "INTERNAL_ERROR" }));
        if (!response.ok) throw new ApiError(body.code);
        return body;
    }

    async connect(path, options) {
        try {
            return await fetch(this.baseUrl + path, options);
        } catch {
            throw new ApiError("NO_CONNECTION");
        }
    }
}

function pathOf(personId) {
    return `/people/${encodeURIComponent(personId)}`;
}
