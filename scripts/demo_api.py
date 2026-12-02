#!/usr/bin/env python3
"""Démo de l'API REST de TubeMastery (ici uniquement des GET ; voir ApiControllers.java pour POST/PUT/DELETE) (stdlib uniquement).

Usage : python3 scripts/demo_api.py <pseudo> <mot_de_passe> [http://localhost:8080]

L'API est protégée par Spring Security : on se connecte comme le formulaire
web (GET /auth/login -> récupère le jeton CSRF -> POST /auth/login), puis le
cookie de session JSESSIONID est réutilisé pour les appels /api/v1/...
"""
import json
import re
import sys
import urllib.error
import urllib.parse
import urllib.request
from http.cookiejar import CookieJar

if len(sys.argv) < 3:
    sys.exit(__doc__)
USER, PASSWORD = sys.argv[1], sys.argv[2]
BASE = sys.argv[3] if len(sys.argv) > 3 else "http://localhost:8080"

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

users = get("/users", page=0, size=3)
show("GET /users?size=3", users)
for ressource in ("cards", "categories", "bids", "profiles", "channels"):
    show(f"GET /{ressource}?size=2", get(f"/{ressource}", size=2))

if isinstance(users, list) and users:
    uid = users[0].get("id")
    show(f"GET /users/{uid}", get(f"/users/{uid}"))
    show(f"GET /users/{uid}/cards", get(f"/users/{uid}/cards"))

show("GET /cards/999999 (404 attendu)", get("/cards/999999"))
