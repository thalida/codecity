"""The one way out for git on a public deployment.

A loopback proxy every git process inherits. It checks the address it is about to
connect to, so a redirect or a second DNS answer can't get past (see README)."""

from __future__ import annotations

import contextlib
import os
import select
import socket
import socketserver
import threading
from urllib.parse import urlsplit

from api.core.config import hosted
from api.git.hosts import public_addresses

_CONNECT_TIMEOUT_S = 15
_REQUEST_TIMEOUT_S = 30
_MAX_HEAD_BYTES = 64 * 1024
_CHUNK = 256 * 1024
# Connection-scoped, so never forwarded. `connection` is replaced, not dropped.
_HOP_HEADERS = (b"connection:", b"proxy-connection:", b"proxy-authorization:")


class _Refused(Exception):
    """Answered with a status line instead of a connection."""


def _dial(host: str, port: int) -> socket.socket:
    try:
        addresses = public_addresses(host)
    except (OSError, UnicodeError) as e:
        raise _Refused("502 Host Not Found") from e
    if not addresses:
        raise _Refused("403 Not A Public Address")
    for address in addresses:
        # The checked address, never the name: a name could answer differently now.
        with contextlib.suppress(OSError):
            return socket.create_connection((address, port), _CONNECT_TIMEOUT_S)
    raise _Refused("502 Host Unreachable")


def _relay(a: socket.socket, b: socket.socket) -> None:
    """Copy both ways until either side is done. No idle limit: a server can
    think for minutes before a large pack, and clone.py owns giving up."""
    a.settimeout(None)
    b.settimeout(None)
    peer = {a: b, b: a}
    while peer:
        for sock in select.select(list(peer), [], [])[0]:
            data = sock.recv(_CHUNK)
            if not data:
                return
            peer[sock].sendall(data)


class _Handler(socketserver.BaseRequestHandler):
    request: socket.socket

    def _read_head(self) -> tuple[bytes, bytes]:
        self.request.settimeout(_REQUEST_TIMEOUT_S)
        data = b""
        while b"\r\n\r\n" not in data:
            chunk = self.request.recv(_CHUNK)
            if not chunk or len(data) > _MAX_HEAD_BYTES:
                raise _Refused("400 Bad Request")
            data += chunk
        head, _, rest = data.partition(b"\r\n\r\n")
        return head, rest

    def _open(self) -> tuple[socket.socket, bytes]:
        """The upstream socket, and what to send it before relaying."""
        head, rest = self._read_head()
        line, *headers = head.split(b"\r\n")
        try:
            method, target, version = line.decode("ascii").split(" ")
            tunnel = method == "CONNECT"
            url = urlsplit(f"//{target}" if tunnel else target)
            host, port = url.hostname, url.port or (443 if tunnel else 80)
        except ValueError as e:
            raise _Refused("400 Bad Request") from e
        if not host or (not tunnel and url.scheme != "http"):
            raise _Refused("400 Bad Request")
        upstream = _dial(host, port)
        if tunnel:
            self.request.sendall(b"HTTP/1.1 200 Connection established\r\n\r\n")
            return upstream, rest
        # One request per connection: the next could name a different host.
        path = (url.path or "/") + (f"?{url.query}" if url.query else "")
        kept = [h for h in headers if not h.lower().startswith(_HOP_HEADERS)]
        first = f"{method} {path} {version}".encode("ascii")
        return upstream, b"\r\n".join([first, *kept, b"Connection: close", b"", rest])

    def handle(self) -> None:
        with contextlib.suppress(OSError):
            try:
                upstream, opening = self._open()
            except _Refused as e:
                self.request.sendall(
                    f"HTTP/1.1 {e}\r\nContent-Length: 0\r\nConnection: close\r\n\r\n".encode()
                )
                return
            with upstream:
                upstream.sendall(opening)
                _relay(self.request, upstream)


class _Proxy(socketserver.ThreadingTCPServer):
    daemon_threads = True
    # A page load opens several clones' worth of connections at once.
    request_queue_size = 128


def start_proxy() -> _Proxy:
    proxy = _Proxy(("127.0.0.1", 0), _Handler)
    threading.Thread(target=proxy.serve_forever, name="git-egress", daemon=True).start()
    return proxy


def proxy_env(proxy: _Proxy) -> dict[str, str]:
    """What sends git, and the git-lfs it starts, through the proxy."""
    url = f"http://127.0.0.1:{proxy.server_address[1]}"
    names = ("http_proxy", "https_proxy", "all_proxy")
    return {
        **dict.fromkeys((*names, *(n.upper() for n in names)), url),
        "no_proxy": "",
        "NO_PROXY": "",
        # ssh knows nothing of proxies, so it would be a way around this one.
        "GIT_SSH_COMMAND": "false",
    }


def guard_outbound() -> None:
    """Hosted only, at startup. In the process environment, not per call, so a
    git call added later is covered without knowing about this."""
    if hosted():
        os.environ.update(proxy_env(start_proxy()))
