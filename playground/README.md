# Web Playground

Native HTML, CSS and JavaScript served by unprivileged Nginx on localhost:8090 through Compose. No Node installation or build step is required. `docker compose up -d playground` starts only the browser assets. Servers must also be started locally or with the chosen profile.

Select one or more services, choose an endpoint and send. Repeat uses the previous request snapshot; copy-curl uses the current selection. Status checks run every 30 seconds. Only browser-exposed response headers are available, not an unrestricted raw packet capture. Offline/timeout messages are deliberate outcomes.

The interface sends requests directly to localhost:8081–8089 and requires local CORS. It is not a benchmark generator. `node --check playground/app.js` checks syntax when Node is available.
