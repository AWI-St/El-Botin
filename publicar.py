"""Genera juego/index.html y juego/version.json a partir de src/. Ejecutar antes de cada commit."""
import base64, hashlib, json, re
f = lambda n: base64.b64encode(open('src/' + n, 'rb').read()).decode()
css = ('@font-face{font-family:"Pirata One";src:url(data:font/woff2;base64,' + f('pirata-one-latin-400-normal.woff2') + ') format("woff2");font-display:swap}'
       '@font-face{font-family:"Baloo 2 Variable";src:url(data:font/woff2;base64,' + f('baloo-2-latin-wght-normal.woff2') + ') format("woff2");font-weight:400 800;font-display:swap}')
h = open('src/index.html', encoding='utf-8').read().replace('/*FONT*/', css).encode()
v = int(re.search(rb'const VER=(\d+)', h).group(1))
open('juego/index.html', 'wb').write(h)
json.dump({'version': v, 'sha256': hashlib.sha256(h).hexdigest(), 'apk': 1}, open('juego/version.json', 'w'))
print('Versión', v)
