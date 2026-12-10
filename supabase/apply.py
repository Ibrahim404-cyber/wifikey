#!/usr/bin/env python3
"""
apply.py — apply a Supabase migration SQL file to a project via the
Management API /database/query endpoint (server-side SQL, no direct
postgres password needed).

Usage:
  python3 apply.py [0001_init.sql]

Env:
  SUPABASE_ACCESS_TOKEN  (default: ~/.config/supabase/access-token)
  SB_PROJECT_REF         (default: fuptnjprvcmzpmqrrntz)
"""
import json
import os
import sys
import urllib.request
import urllib.error

REF = os.environ.get("SB_PROJECT_REF", "fuptnjprvcmzpmqrrntz")
TOKEN_FILE = os.path.expanduser("~/.config/supabase/access-token")
API = f"https://api.supabase.com/v1/projects/{REF}/database/query"


def token():
    t = os.environ.get("SUPABASE_ACCESS_TOKEN")
    if t:
        return t.strip()
    with open(TOKEN_FILE) as f:
        return f.read().strip()


def split_statements(sql):
    """Split SQL on top-level ';' respecting single quotes and $$ dollar quotes."""
    stmts, buf = [], []
    i, n = 0, len(sql)
    while i < n:
        c = sql[i]
        if c == "'":
            buf.append(c); i += 1
            while i < n and sql[i] != "'":
                if sql[i] == "\\":
                    buf.append(sql[i]); i += 1
                buf.append(sql[i]); i += 1
            if i < n:
                buf.append(sql[i]); i += 1
        elif sql[i:i+2] == "$$":
            j = sql.find("$$", i + 2)
            if j == -1:
                buf.append(sql[i:]); i = n
            else:
                buf.append(sql[i:j+2]); i = j + 2
        elif c == ";":
            s = "".join(buf).strip()
            if s:
                stmts.append(s)
            buf = []
            i += 1
        else:
            buf.append(c); i += 1
    s = "".join(buf).strip()
    if s:
        stmts.append(s)
    return stmts


def run(query, idx):
    req = urllib.request.Request(
        API,
        data=json.dumps({"query": query}).encode(),
        headers={
            "Authorization": "Bearer " + token(),
            "Content-Type": "application/json",
        },
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=60) as r:
            body = r.read().decode()
        return (idx, "OK", body)
    except urllib.error.HTTPError as e:
        return (idx, "ERR", f"{e.code} {e.read().decode()[:300]}")


def main():
    path = sys.argv[1] if len(sys.argv) > 1 else os.path.join(
        os.path.dirname(os.path.abspath(__file__)), "0001_init.sql")
    sql = open(path).read()
    stmts = split_statements(sql)
    print(f"applying {len(stmts)} statements from {os.path.basename(path)} -> {REF}")
    fails = 0
    for i, s in enumerate(stmts, 1):
        idx, status, body = run(s, i)
        short = " ".join(s.split())[:70]
        print(f"[{idx:02d}] {status}  {short}")
        if status == "ERR":
            fails += 1
            print("       " + body)
    print(f"done — {len(stmts) - fails} ok, {fails} failed")
    sys.exit(1 if fails else 0)


if __name__ == "__main__":
    main()
