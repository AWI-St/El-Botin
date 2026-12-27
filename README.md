# El botín

Cuatro juegos de puzle piratas, sin anuncios. APK: rama `apk`.

- El juego se edita en `src/index.html`.
- Para publicar una versión: subir `VER` y `NOVEDADES`, ejecutar `python3 publicar.py` y hacer push a `main`. Los móviles la bajan solos.
- Si cambia la propia app (Java, icono), subir `versionCode` en `app/build.gradle` y `apk` en `publicar.py`.
- GitHub compila el APK sin firmar en la rama `sin-firmar`. Se firma con `firma/firmar.py` y se sube a la rama `apk`.
- `firma/botin.p12` va cifrado. Sin su clave no se pueden sacar APK que se instalen encima.
