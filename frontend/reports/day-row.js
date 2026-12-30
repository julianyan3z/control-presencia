import { showDate, showMinutes, showTime } from "../shared/dates.js";
import { element } from "../shared/dom.js";
import { INCIDENTS, STATUS } from "./labels.js";

/** One row of the table with everything that happened on a day. */
export function dayRow(day) {
    const row = element("tr");
    row.append(
        element("td", showDate(day.date)),
        statusCell(day.status),
        element("td", day.planned.map(plannedText).join("\n")),
        element("td", day.sessions.map(sessionText).join("\n")),
        element("td", showMinutes(day.workedMinutes)),
        element("td", showMinutes(day.balanceMinutes)),
        element("td", day.incidents.map(incidentText).join("\n")),
    );
    return row;
}

export function statusLabel(status) {
    const { text, kind } = STATUS[status];
    return element("span", text, `status ${kind}`);
}

function statusCell(status) {
    const cell = element("td");
    cell.append(statusLabel(status));
    return cell;
}

function plannedText(interval) {
    const hours = `${showTime(interval.start)}–${showTime(interval.end)}`;
    return interval.attendanceRequired ? hours : `${hours} (localizada)`;
}

function sessionText(session) {
    const end = session.end ? showTime(session.end) : "sin salida";
    return `${showTime(session.start)}–${end}`;
}

function incidentText(incident) {
    const name = INCIDENTS[incident.type];
    return incident.minutes > 0 ? `${name}: ${showMinutes(incident.minutes)}` : name;
}
