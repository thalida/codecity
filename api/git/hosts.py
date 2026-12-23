"""Which hosts a public deployment will connect to on a visitor's behalf.

clone.py asks before running git, for a clear answer early. egress.py asks again
for every connection git then makes."""

from __future__ import annotations

import ipaddress
import re
import socket
from urllib.parse import urlsplit

_SCP_HOST = re.compile(r"^[^@/]+@(\[[^\]]+\]|[^:/]+):")


def _host_of(url: str) -> str | None:
    if scp := _SCP_HOST.match(url):
        return scp[1].strip("[]")
    try:
        return urlsplit(url).hostname
    except ValueError:
        return None


def public_addresses(host: str) -> list[str]:
    """What `host` resolves to, or nothing if any of it isn't publicly routable:
    git may connect to whichever answers. Raises OSError if it doesn't resolve."""
    found = socket.getaddrinfo(host, None, type=socket.SOCK_STREAM)
    addresses = list(dict.fromkeys(str(entry[4][0]) for entry in found))
    if all(ipaddress.ip_address(a.partition("%")[0]).is_global for a in addresses):
        return addresses
    return []


def is_public_host(url: str) -> bool:
    """Whether every address `url`'s host resolves to is publicly routable.

    A name that doesn't resolve passes: git fails on it too, and says why."""
    host = _host_of(url)
    if not host:
        return False
    try:
        return bool(public_addresses(host))
    except (OSError, UnicodeError):
        return True
