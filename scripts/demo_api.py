#!/usr/bin/env python3
"""
Usage : python3 scripts/demo_api.py <pseudo> <mot_de_passe>
"""
import json
import re
import sys
import urllib.error
import urllib.parse
import urllib.request
from http.cookiejar import CookieJar

BASE = "http://localhost:8080"
USERNAME = "BerretMan"
YOUTUBER = "cyprien"
AUCTION_ID = 1

if len(sys.argv) != 3:
    sys.exit(__doc__)
USER, PASSWORD = sys.argv[1], sys.argv[2]

opener = urllib.request.build_opener(urllib.request.HTTPCookieProcessor(CookieJar()))


def login():
    html = opener.open(f"{BASE}/auth/login").read().decode()
    m = re.search(r'name="_csrf"[^>]*value="([^"]+)"', html) or \
        re.search(r'value="([^"]+)"[^>]*name="_csrf"', html)
    data = {"username": USER, "password": PASSWORD}
    if m:
        data["_csrf"] = m.group(1)
    resp = opener.open(f"{BASE}/auth/login", urllib.parse.urlencode(data).encode())
    if "error" in resp.geturl():
        sys.exit("Connexion refusée : mauvais identifiants ?")


def get(path, **params):
    url = f"{BASE}/api/v1{path}"
    if params:
        url += "?" + urllib.parse.urlencode(params)
    try:
        body = opener.open(url).read()
    except urllib.error.HTTPError as e:
        return {"erreur": e.code, "url": url}
    try:
        return json.loads(body)
    except json.JSONDecodeError:
        sys.exit(f"Réponse non-JSON sur {url} : session non authentifiée ?")


def show(titre, data):
    print(f"\n=== {titre} ===")
    print(json.dumps(data, indent=2, ensure_ascii=False)[:800])


login()
print("Connecté.")

show(f"Utilisateur {USERNAME}", get(f"/users/by-name/{urllib.parse.quote(USERNAME, safe='')}"))
show(f"Youtubeur {YOUTUBER}", get(f"/channels/{urllib.parse.quote(YOUTUBER, safe='')}"))
show(f"Enchère {AUCTION_ID}", get(f"/auctions/{AUCTION_ID}"))
