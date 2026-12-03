# Communication patterns

## Implemented in 0.1.0

The client opens an HTTP request, the server sends one JSON response, and the request completes. `/api/rest/delayed` waits before that response; it does not stream and is not long polling because no application event controls completion. HTTP keep-alive may reuse a connection for subsequent requests, but is not an application subscription.

```mermaid
sequenceDiagram
  participant P as Playground / curl
  participant S as Selected server
  P->>S: GET /api/rest/delayed?delayMs=1000
  Note over S: sleep / Mono timer / coroutine delay
  S-->>P: 200 application/json + Message
```

`GET /api/info` identifies the running implementation. `GET /health` checks this listener, not a database or external dependency. JSON and HTTP status are a shared contract; engine-specific headers need not match. CORS controls which browser origins may read the response, not whether curl can make a request.

The browser can see only safelisted/exposed response headers. This lab exposes Content-Type, Content-Length, Date and Server where present; an engine may omit a header. Fetch timing includes scheduling, network transfer and body consumption. It does not reveal wire-level packet state, connection pooling or exact server-only time.

## Planned, not implemented

| Version | Pattern | Core distinction |
|---|---|---|
| 0.2 | Short polling | repeated independent requests |
| 0.2 | Long polling | response waits for an application event or timeout |
| 0.2 | SSE | one HTTP response streams text/event-stream events server → client |
| 0.3 | WebSocket | upgraded persistent bidirectional channel |
| 0.3 | Webhook | server initiates an HTTP callback to another server |
| 0.3 | NDJSON | newline-delimited objects in a streaming response |

SSE event framing, reconnect/cancel lifecycle, WebSocket messages, backpressure and connection metrics are future exercises. There are no placeholder endpoints or UI buttons for them in this release.
