#!/usr/bin/env python3
"""Probe selected real listeners after Compose. Uses only Python's standard library."""
import argparse
import json
import time
import urllib.error
import urllib.request

SERVICES = {
    'mvc-tomcat': (8081, 'Tomcat', 'TomcatWebServer'),
    'mvc-jetty': (8082, 'Jetty', 'JettyServletWebServer'),
    'webflux-netty': (8083, 'Reactor Netty', 'NettyWebServer'),
    'webflux-tomcat': (8084, 'Tomcat', 'TomcatWebServer'),
    'webflux-jetty': (8085, 'Jetty', 'JettyWebServer'),
    'ktor-netty': (8086, 'Netty', 'NettyApplicationEngine'),
    'ktor-cio': (8087, 'CIO', 'CIOApplicationEngine'),
    'ktor-tomcat': (8088, 'Tomcat', 'TomcatApplicationEngine'),
    'ktor-jetty': (8089, 'Jetty', 'JettyApplicationEngine'),
}


def fetch(url, origin=None):
    request = urllib.request.Request(url, headers={'Origin': origin} if origin else {})
    try:
        response = urllib.request.urlopen(request, timeout=15)
    except urllib.error.HTTPError as error:
        response = error
    with response:
        return response.status, response.headers, response.read().decode()


def check(service, host='localhost'):
    port, engine, runtime_class = SERVICES[service]
    base = 'http://{}:{}'.format(host, port)
    deadline = time.monotonic() + 120
    while True:
        try:
            if fetch(base + '/health')[0] == 200:
                break
        except (OSError, urllib.error.URLError):
            pass
        if time.monotonic() >= deadline:
            raise AssertionError(service + ' did not become healthy')
        time.sleep(1)

    def get_json(path, expected_status=200):
        status, headers, body = fetch(base + path)
        assert status == expected_status, (service, path, status, body)
        assert headers.get_content_type() == 'application/json', headers
        return json.loads(body)

    assert get_json('/health') == {'status': 'UP'}
    info = get_json('/api/info')
    required = {'serviceId', 'applicationVersion', 'framework', 'frameworkVersion', 'engine',
                'engineVersion', 'javaVersion', 'kotlinVersion', 'concurrencyModel'}
    assert required <= set(info) and all(isinstance(info[key], str) for key in required), info
    framework = 'Spring MVC' if service.startswith('mvc-') else 'Spring WebFlux' if service.startswith('webflux-') else 'Ktor'
    assert info['applicationVersion'] == '0.1.0' and info['framework'] == framework, info
    assert info['serviceId'] == service and info['engine'] == engine, info
    assert info['runtimeEngineClass'].endswith(runtime_class), info
    assert info['javaVersion'].startswith('25'), info
    assert all(info[k] and info[k] != 'unknown' for k in (
        'frameworkVersion', 'engineVersion', 'kotlinVersion', 'concurrencyModel')), info
    greeting = {'message': 'Hello from JVM Web Frameworks Lab'}
    assert get_json('/api/rest') == greeting
    start = time.monotonic()
    assert get_json('/api/rest/delayed?delayMs=150') == greeting
    assert .12 <= time.monotonic() - start < 10
    assert get_json('/api/rest/delayed?delayMs=0&DelayMs=bad') == greeting
    for query in ('delayMs', 'delayMs&delayMs=1'):
        assert get_json('/api/rest/delayed?' + query, 400) == {
            'error': 'delayMs must be an integer between 0 and 10000'}
    for value in ('-1', '10001', 'bad', '', '1.2', '1&delayMs=2'):
        assert get_json('/api/rest/delayed?delayMs=' + value, 400) == {
            'error': 'delayMs must be an integer between 0 and 10000'}
    _, headers, _ = fetch(base + '/api/rest', 'http://localhost:8090')
    assert headers.get('Access-Control-Allow-Origin') == 'http://localhost:8090'
    status, _, metrics = fetch(base + ('/metrics' if service.startswith('ktor-') else '/actuator/prometheus'))
    assert status == 200
    for name in ('lab_http_requests_seconds_count', 'lab_http_requests_seconds_bucket',
                 'lab_http_active_requests', 'lab_http_errors_total', 'jvm_threads_live_threads',
                 'jvm_memory_used_bytes', 'process_cpu_usage', 'process_uptime_seconds'):
        assert name in metrics, (service, name)
    assert 'service="{}"'.format(service) in metrics
    print('{}: OK — {} {} ({})'.format(service, engine, info['engineVersion'], info['runtimeEngineClass']))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--services', default='all', help='all or comma-separated service IDs')
    parser.add_argument('--port', type=int, help='override host port when checking exactly one service')
    args = parser.parse_args()
    selected = list(SERVICES) if args.services == 'all' else args.services.split(',')
    if not selected or any(service not in SERVICES for service in selected):
        parser.error('unknown service ID')
    if args.port is not None:
        if len(selected) != 1 or not 1 <= args.port <= 65535:
            parser.error('--port requires exactly one service and a valid TCP port')
        _, engine, runtime_class = SERVICES[selected[0]]
        SERVICES[selected[0]] = (args.port, engine, runtime_class)
    for service in selected:
        check(service)


if __name__ == '__main__':
    main()
