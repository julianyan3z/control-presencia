import { HttpPresenceApi } from "./http-presence-api.js";

/** The only place that chooses the adapter. To change how the webs communicate, change this line. */
export const api = new HttpPresenceApi("http://localhost:8080/api");
