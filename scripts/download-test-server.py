#!/usr/bin/env python3
"""Local download test server, reachable from a device via `adb reverse`."""
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

SAMPLE = bytes(range(256)) * (6 * 1024)      # 1.5 MiB
SLOW = bytes(range(256)) * (32 * 1024)       # 8 MiB


class Handler(BaseHTTPRequestHandler):
    def log_message(self, fmt, *args):
        print(fmt % args, flush=True)

    def do_GET(self):
        path = self.path.split("?", 1)[0]
        if path in ("/", "/download.html"):
            body = ("""<!doctype html><meta name=viewport content='width=device-width'>
            <h1>Pectin download tests</h1>
            <p><a href="/sample.bin">sample.bin (Content-Disposition)</a></p>
            <p><a href="/slow.bin">slow.bin (pause/resume)</a></p>
            <p><a href="/unicode.txt">unicode filename</a></p>
            <p><a href="/missing.bin">404 error</a></p>
            <p><a href="data:text/plain;base64,SGVsbG8gZnJvbSBkYXRhIFVSTCE=" download="data-url.txt">data URL</a></p>
            """).encode()
            self.send_response(200)
            self.send_header("Content-Type", "text/html; charset=utf-8")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)
            return
        if path == "/missing.bin":
            body = b"not found"
            self.send_response(404)
            self.send_header("Content-Type", "application/octet-stream")
            self.send_header("Content-Disposition", 'attachment; filename="missing.bin"')
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)
            return
        if path == "/unicode.txt":
            body = b"unicode filename\n"
            self.send_response(200)
            self.send_header("Content-Type", "text/plain; charset=utf-8")
            self.send_header("Content-Disposition", "attachment; filename*=UTF-8''%E6%B5%8B%E8%AF%95.txt")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)
            return
        if path == "/sample.bin":
            self._send_attachment(SAMPLE, "sample.bin", "application/octet-stream", slow=False)
            return
        if path == "/slow.bin":
            self._send_attachment(SLOW, "slow.bin", "application/octet-stream", slow=True)
            return
        self.send_error(404)

    def _send_attachment(self, body, filename, mime, slow):
        start = 0
        rng = self.headers.get("Range")
        if rng and rng.startswith("bytes="):
            try:
                start = int(rng[6:].split("-", 1)[0])
            except ValueError:
                start = 0
        if start >= len(body):
            self.send_response(416)
            self.send_header("Content-Range", f"bytes */{len(body)}")
            self.end_headers()
            return
        part = body[start:]
        self.send_response(206 if start else 200)
        self.send_header("Content-Type", mime)
        self.send_header("Content-Disposition", f'attachment; filename="{filename}"')
        self.send_header("Content-Length", str(len(part)))
        self.send_header("Accept-Ranges", "bytes")
        if start:
            self.send_header("Content-Range", f"bytes {start}-{len(body)-1}/{len(body)}")
        self.end_headers()
        if slow:
            for i in range(0, len(part), 64 * 1024):
                self.wfile.write(part[i:i + 64 * 1024])
                self.wfile.flush()
                time.sleep(0.35)
        else:
            self.wfile.write(part)


if __name__ == "__main__":
    ThreadingHTTPServer(("127.0.0.1", 8000), Handler).serve_forever()
