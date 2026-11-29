#!/usr/bin/env python3
"""Schreibt assets/version.js und assets/manifest.txt. Nach jeder Änderung an assets/ ausführen, dann pushen."""
import hashlib, os, time
A = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'assets')
def sha(p): return hashlib.sha256(open(p, 'rb').read()).hexdigest()
files = sorted(os.path.relpath(os.path.join(d, f), A) for d, _, fs in os.walk(A) for f in fs if f not in ('manifest.txt', 'version.js'))
new = {f: sha(os.path.join(A, f)) for f in files}
built, old = 0, {}
try:
    lines = open(os.path.join(A, 'manifest.txt')).read().splitlines()
    built = int(lines[0].split()[1])
    old = dict(reversed(l.split(' ', 1)) for l in lines[1:] if l)
    old.pop('version.js', None)
except Exception: pass
if new != old: built = max(int(time.time()), built + 1)
open(os.path.join(A, 'version.js'), 'w').write('var BUILT = %d;\n' % built)
new['version.js'] = sha(os.path.join(A, 'version.js'))
open(os.path.join(A, 'manifest.txt'), 'w').write('built %d\n' % built + ''.join('%s %s\n' % (h, f) for f, h in sorted(new.items())))
print('Stand', built, '-', len(new), 'Dateien')
