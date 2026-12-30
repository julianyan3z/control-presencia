package software.ulpgc.presence.infrastructure.adapters.in.http;

/** Error returned to the client. The code never changes, so each frontend can translate it. */
record ErrorJson(String code, String message) {}
