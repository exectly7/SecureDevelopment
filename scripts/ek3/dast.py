"""HTTP checks for the disposable EK3 instance only."""
import json
import os
import sys
from http.client import HTTPConnection
from http.cookies import SimpleCookie

tokens = {}
roles = {101: "CLIENT", 102: "CLIENT", 103: "ADMIN", 104: "ENGINEER", 105: "SUPERUSER"}


def check(condition, message):
    if not condition:
        raise SystemExit("FAIL " + message)


def request(user, path, expected, data=None, cookie=None, ajax=False):
    headers = {}
    if user in tokens and not cookie:
        headers["Authorization"] = "Bearer " + tokens[user]
    if cookie:
        headers["Cookie"] = "refreshToken=" + cookie
    if ajax:
        headers["X-Requested-With"] = "XMLHttpRequest"
    if data is not None:
        headers["Content-Type"] = "application/json"
    method = "POST" if data is not None or cookie else "GET"
    conn = HTTPConnection("127.0.0.1", int(sys.argv[1]), timeout=10)
    conn.request(method, "/api" + path, json.dumps(data) if data is not None else None, headers)
    response = conn.getresponse()
    body = response.read()
    conn.close()
    print(user, roles.get(user, "anonymous"), method, path, response.status, flush=True)
    check(response.status in expected, "HTTP status")
    check(response.getheader("X-Content-Type-Options") == "nosniff", "nosniff")
    check("no-store" in response.getheader("Cache-Control", ""), "cache")
    check(b'passwordHash' not in body and b'refreshToken' not in body, "private fields")
    if body:
        check("json" in response.getheader("Content-Type", ""), "content type")
    return json.loads(body) if body else None, response.getheader("Set-Cookie")


def refresh_value(header):
    cookie = SimpleCookie(header)["refreshToken"]
    check(cookie["httponly"] and cookie["secure"] and cookie["samesite"] == "Lax"
          and cookie["path"] == "/api/auth" and cookie.value, "refresh cookie")
    return cookie.value


request(0, "/orders", [401])
for uid, role in roles.items():
    login, header = request(uid, "/auth/login", [200], {
        "email": f"{uid}@example.test", "password": os.environ["TEST_PASSWORD"]
    })
    tokens[uid] = login["token"]
    refresh = refresh_value(header)
    profile, _ = request(uid, "/user/me", [200])
    check(profile["id"] == uid and profile["roles"] == [role], "profile")

order, _ = request(103, "/orders", [201], {"clientId": 101, "model": "Test", "description": "EK3"})
path = f"/orders/{order['id']}"
request(104, "/orders/diagnostics", [200])
request(105, "/user", [200])
own, _ = request(101, path, [200])
check(own["clientId"] == 101, "owner")
request(102, path, [404])
other, _ = request(102, "/orders", [200])
check(other == [], "another client's list")

print("Cookie only, without X-Requested-With")
for action in ("refresh", "logout"):
    request(105, "/auth/" + action, range(400, 500), cookie=refresh)
print("Cookie with X-Requested-With")
_, header = request(105, "/auth/refresh", [200], cookie=refresh, ajax=True)
rotated = refresh_value(header)
check(rotated != refresh, "rotation")
request(105, "/auth/logout", [204], cookie=rotated, ajax=True)
request(105, "/auth/refresh", [401], cookie=rotated, ajax=True)
print("PASS status, nosniff, no-store, JSON, private fields, roles, ownership, cookie flags, rotation, logout")
