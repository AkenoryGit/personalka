"""Fixture-only TLS reverse proxy: binds loopback and forwards only to the loopback Ktor test instance."""
import http.client
import http.server
import ssl
import sys
import urllib.parse

HOST = "assistant.example.test"
HOP = {"connection", "transfer-encoding", "keep-alive", "proxy-authenticate", "proxy-authorization", "te", "trailers", "upgrade", "content-length"}

class Handler(http.server.BaseHTTPRequestHandler):
    def log_message(self, *_):
        # No credentials/request URLs in fixture logs.
        pass

    def do_GET(self):
        self.forward()

    def do_POST(self):
        self.forward()

    def forward(self):
        parsed = urllib.parse.urlsplit(self.path)
        if self.headers.get("Host") not in {HOST,"10.0.2.2","10.0.2.2:443"} or parsed.scheme or parsed.netloc:
            self.send_error(400)
            return
        if not (parsed.path == "/health" or parsed.path == "/assistant"
                or parsed.path == "/mcp" or parsed.path.startswith(("/mcp/","/.well-known/"))
                or parsed.path.startswith("/assistant/") or parsed.path.startswith("/api/v1/")
                or parsed.path in {"/admin", "/admin.css", "/cabinet.css"} or parsed.path.startswith("/admin/")):
            self.send_error(404)
            return
        n = int(self.headers.get("Content-Length", "0"))
        if n < 0 or n > 65536:
            self.send_error(413)
            return
        body = self.rfile.read(n) if n else None
        headers = {k: v for k, v in self.headers.items() if k.lower() not in HOP}
        headers["X-Forwarded-Proto"] = "https"
        if n:
            headers["Content-Length"] = str(n)
        conn = http.client.HTTPConnection("127.0.0.1", 8090, timeout=15)
        try:
            conn.request(self.command, self.path, body, headers)
            reply = conn.getresponse()
            payload = reply.read()
            self.send_response(reply.status)
            for name, value in reply.getheaders():
                if name.lower() not in HOP:
                    self.send_header(name, value)
            self.send_header("Content-Length", str(len(payload)))
            self.end_headers()
            self.wfile.write(payload)
        finally:
            conn.close()

server = http.server.ThreadingHTTPServer(("127.0.0.1", 443), Handler)
context = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
context.load_cert_chain(sys.argv[1], sys.argv[2])
server.socket = context.wrap_socket(server.socket, server_side=True)
server.serve_forever()
